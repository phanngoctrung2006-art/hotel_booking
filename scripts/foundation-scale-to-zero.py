"""Scale the five StayViet ECS services to zero, then temporarily stop RDS.

Run from AWS CloudShell in the Learner Lab, or with a temporary authenticated
AWS SDK session. By default this only shows ECS counts and the RDS status.
"""

import argparse
import sys
import time

import boto3
from botocore.exceptions import BotoCoreError, ClientError


REGION = "us-east-1"
ACCOUNT = "109149227903"
CLUSTER = "hotel-cluster"
DB_INSTANCE = "hotel-mysql"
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


def describe_database(rds):
    result = rds.describe_db_instances(DBInstanceIdentifier=DB_INSTANCE)
    instances = result["DBInstances"]
    expected_arn = f"arn:aws:rds:{REGION}:{ACCOUNT}:db:{DB_INSTANCE}"
    if len(instances) != 1 or instances[0]["DBInstanceArn"] != expected_arn:
        raise RuntimeError("The expected StayViet RDS instance could not be verified.")
    database = instances[0]
    if database["Engine"] != "mysql" or database.get("DBClusterIdentifier"):
        raise RuntimeError(f"Unexpected database engine or cluster configuration for {DB_INSTANCE}.")
    return database


def stop_database(rds):
    database = describe_database(rds)
    status = database["DBInstanceStatus"]
    if status == "stopped":
        print(f"{DB_INSTANCE}: already stopped.")
        return
    if status != "stopping":
        if status != "available":
            raise RuntimeError(f"{DB_INSTANCE} is {status}; wait until it is available before retrying.")
        rds.stop_db_instance(DBInstanceIdentifier=DB_INSTANCE)
        print(f"{DB_INSTANCE}: stop requested.", flush=True)

    deadline = time.monotonic() + 20 * 60
    while time.monotonic() < deadline:
        status = describe_database(rds)["DBInstanceStatus"]
        if status == "stopped":
            print(f"{DB_INSTANCE}: stopped. Database storage and backups are retained.")
            return
        if status not in ("available", "stopping"):
            raise RuntimeError(f"Unexpected RDS status while stopping {DB_INSTANCE}: {status}.")
        time.sleep(15)
    raise RuntimeError(f"Timed out waiting for {DB_INSTANCE} to stop; check its status in RDS Console.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apply", action="store_true", help="Stop the five ECS services, then temporarily stop hotel-mysql.")
    args = parser.parse_args()

    session = boto3.Session(region_name=REGION)
    who = session.client("sts", endpoint_url=f"https://sts.{REGION}.amazonaws.com").get_caller_identity()
    if who["Account"] != ACCOUNT:
        raise RuntimeError("The authenticated account is not the verified StayViet Learner Lab.")
    ecs = session.client("ecs", endpoint_url=f"https://ecs.{REGION}.amazonaws.com")
    rds = session.client("rds", endpoint_url=f"https://rds.{REGION}.amazonaws.com")
    services = describe_services(ecs)
    print_counts(services)
    database = describe_database(rds)
    print(f"{DB_INSTANCE}: status={database['DBInstanceStatus']}")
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
        raise RuntimeError("At least one service still has tasks. RDS shutdown cannot proceed.")
    print("All five StayViet application services have zero tasks.")
    stop_database(rds)


if __name__ == "__main__":
    try:
        main()
    except (BotoCoreError, ClientError, RuntimeError) as exc:
        print(f"Scale-to-zero stopped: {type(exc).__name__}: {exc}", file=sys.stderr)
        sys.exit(1)
