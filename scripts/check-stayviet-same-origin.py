"""GET-only same-origin connectivity probe for the approved StayViet edge."""
import argparse
import http.client
import ipaddress
import json
import re
import socket
import sys

PUBLIC = re.compile(r"https://([a-z0-9]{10,32}\.execute-api\.us-east-1\.amazonaws\.com)")
PRIVATE = re.compile(r"http://(internal-[a-z0-9-]+\.us-east-1\.elb\.amazonaws\.com):8090")
PRIVATE_NETWORKS = tuple(map(ipaddress.ip_network, ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")))
LIMIT = 64 * 1024


class ProbeError(RuntimeError):
    pass


def open_origin(origin):
    origin = origin.removesuffix("/")
    if match := PUBLIC.fullmatch(origin):
        host = match[1]
        return host, lambda: http.client.HTTPSConnection(host, 443, timeout=12)
    if match := PRIVATE.fullmatch(origin):
        host = match[1]
        records = socket.getaddrinfo(host, 8090, socket.AF_INET, socket.SOCK_STREAM)
        addresses = sorted({ipaddress.ip_address(item[4][0]) for item in records})
        if not addresses or not all(any(ip in net for net in PRIVATE_NETWORKS) for ip in addresses):
            raise ProbeError("Private ALB DNS did not resolve exclusively to RFC1918 IPv4 addresses.")
        return f"{host}:8090", lambda: http.client.HTTPConnection(str(addresses[0]), 8090, timeout=12)
    raise ProbeError("Expected a us-east-1 execute-api HTTPS origin or a private ALB HTTP :8090 origin.")


def get(authority, connection_factory, path):
    # http.client goes directly to the verified origin without env proxies or redirect handling.
    connection = connection_factory()
    try:
        connection.request("GET", path, headers={"Host": authority, "Accept-Encoding": "identity"})
        response = connection.getresponse()
        return response.status, response.headers.get_content_type(), response.read(LIMIT)
    finally:
        connection.close()


def check(fetch):
    checks = (
        ("/", 200, "text/html"),
        ("/api/rooms/destinations", 200, "application/json"),
        ("/api/auth/staff", 401, "application/json"),
        ("/api/bookings", 401, "application/json"),
        ("/api/notifications", 401, "application/json"),
        ("/api/auth/internal", 404, "text/plain"),
        ("/api/not-a-service", 404, "text/plain"),
    )
    for path, expected_status, expected_type in checks:
        status, content_type, body = fetch(path)
        print(f"GET {path}: {status}", flush=True)
        if (status, content_type) != (expected_status, expected_type):
            raise ProbeError(f"Expected {expected_status} {expected_type} at {path}.")
        if path == "/" and b"<html" not in body.lower():
            raise ProbeError("Homepage did not return HTML.")
        if path == "/api/rooms/destinations":
            items = json.loads(body)
            if not isinstance(items, list) or not items or not all(isinstance(item, str) for item in items):
                raise ProbeError("Room did not return a non-empty destination list.")
            print(f"Room demo destinations: {len(items)}", flush=True)
        if status == 401:
            error = json.loads(body)
            if not isinstance(error, dict) or error.get("code") != "SIGN_IN_REQUIRED":
                raise ProbeError(f"Expected StayViet SIGN_IN_REQUIRED at {path}, not an intermediary 401.")
        if status == 404 and body.strip() != b"Not found":
            raise ProbeError(f"Expected the private listener's fixed 404 at {path}.")
    print("STAYVIET_SAME_ORIGIN_ANONYMOUS_OK")
    print("Not tested: authenticated login, booking, upload, or notification delivery.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--origin", required=True, help="Approved Gateway HTTPS URL or verified internal ALB :8090.")
    args = parser.parse_args()
    try:
        authority, connection_factory = open_origin(args.origin)
        check(lambda path: get(authority, connection_factory, path))
    except ProbeError as exc:
        print(f"STOP: {exc}", file=sys.stderr)
        return 2
    except (OSError, http.client.HTTPException, ValueError) as exc:
        print(f"STOP: {type(exc).__name__} (network or response format)", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
