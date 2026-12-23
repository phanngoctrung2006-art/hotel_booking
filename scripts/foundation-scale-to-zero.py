"""Scale the five existing StayViet ECS services to zero before a foundation update.

Run from AWS CloudShell in the Learner Lab, or with a temporary authenticated
AWS SDK session. By default this only shows current desired and running counts.
"""

import argparse
import sys

import boto3
from botocore.exceptions import BotoCoreError, ClientError


REGION = "us-east-1"
ACCOUNT = "109149227903"
CLUSTER = "hotel-cluster"
SERVICES = (
    "hotel-frontend",
    "stayviet-user-869d47c0",
    "stayviet-room-869d47c0",
    "stayviet-booking-869d47c0",
    "stayviet-notification-869d47c0",
)


def describe_services(ecs):
    result = ecs.describe_services(cluster=CLUSTER, services=list(SERVICES))
    by_name = {service["serviceName"]: service for service in result["services"]}
    if result.get("failures") or set(by_name) != set(SERVICES):
        raise RuntimeError("The five expected StayViet services could not be verified.")
    for service in by_name.values():
        if service["status"] != "ACTIVE" or service.get("schedulingStrategy") != "REPLICA":
            raise RuntimeError(f"Unexpected ECS service state or scheduling strategy for {service['serviceName']}")
    return by_name


def print_counts(services):
    for name in SERVICES:
        service = services[name]
        print(f"{name}: desired={service['desiredCount']} running={service['runningCount']} pending={service['pendingCount']}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true", help="Stop the five application services and wait for zero tasks.")
    args = parser.parse_args()

    session = boto3.Session(region_name=REGION)
    who = session.client("sts", endpoint_url=f"https://sts.{REGION}.amazonaws.com").get_caller_identity()
    if who["Account"] != ACCOUNT:
        raise RuntimeError("The authenticated account is not the verified StayViet Learner Lab.")
    ecs = session.client("ecs", endpoint_url=f"https://ecs.{REGION}.amazonaws.com")
    services = describe_services(ecs)
    print_counts(services)
    if not args.apply:
        return

    for name, service in services.items():
        if service["desiredCount"] != 0:
            ecs.update_service(cluster=CLUSTER, service=name, desiredCount=0)
    ecs.get_waiter("services_stable").wait(cluster=CLUSTER, services=list(SERVICES),
                                           WaiterConfig={"Delay": 15, "MaxAttempts": 40})
    services = describe_services(ecs)
    print_counts(services)
    if any(service[key] != 0 for service in services.values()
           for key in ("desiredCount", "runningCount", "pendingCount")):
        raise RuntimeError("At least one service still has tasks. Do not proceed with the foundation update.")
    print("All five StayViet application services have zero tasks.")


if __name__ == "__main__":
    try:
        main()
    except (BotoCoreError, ClientError, RuntimeError) as exc:
        print(f"Scale-to-zero stopped: {type(exc).__name__}: {exc}", file=sys.stderr)
        sys.exit(1)
