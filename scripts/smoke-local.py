"""Smoke test against a disposable StayViet instance with local-room-demo.sql loaded."""
import argparse
import concurrent.futures
import datetime
import json
import os
import subprocess
from pathlib import Path
import struct
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
import zlib


def api(path, *, method="GET", data=None, token=None, headers=None, raw=False):
    request_headers = dict(headers or {})
    if token:
        request_headers["Authorization"] = "Bearer " + token
    if data is not None and not isinstance(data, bytes):
        data = json.dumps(data).encode()
        request_headers["Content-Type"] = "application/json"
    request = urllib.request.Request(base + path, data=data, headers=request_headers, method=method)
    try:
        response = urllib.request.urlopen(request, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        body = response.read()
        if raw or not body:
            return response.status, body
        if "json" not in response.headers.get("content-type", ""):
            return response.status, body.decode(errors="replace")[:300]
        return response.status, json.loads(body)


def expect(expected, path, **kwargs):
    actual, content = api(path, **kwargs)
    if actual != expected:
        raise AssertionError(f"{path}: expected {expected}, returned {actual}, code={content.get('code') if isinstance(content,dict) else content}")
    return content


def tiny_png():
    def chunk(name, data):
        body = name + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body))
    return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 1, 1, 8, 2, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(b"\x00\x22\x77\x66")) + chunk(b"IEND", b""))


def document():
    boundary = uuid.uuid4().hex
    body = (f'--{boundary}\r\nContent-Disposition: form-data; name="type"\r\n\r\nCCCD\r\n'
            f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="sample.png"\r\n'
            'Content-Type: image/png\r\n\r\n').encode() + tiny_png() + f'\r\n--{boundary}--\r\n'.encode()
    return expect(200, "/api/bookings/documents", method="POST", token=customer, data=body,
                  headers={"Content-Type": f"multipart/form-data; boundary={boundary}"})["id"]


def payload(types, check_in, check_out):
    return {
        "hotelId": 9101, "checkIn": check_in, "checkOut": check_out,
        "slots": [{"slotId": str(index), "roomTypeId": kind, "guests": [{"name": f"Khách thử {index}", "documentId": document()}]}
                  for index, kind in enumerate(types)],
    }


def poll(path, predicate, token, timeout=25):
    until = time.monotonic() + timeout
    while time.monotonic() < until:
        value = expect(200, path, token=token)
        if predicate(value):
            return value
        time.sleep(0.4)
    raise AssertionError("Timed out waiting for " + path)


def approve_order(path):
    poll(path, lambda booking: booking.get("approvalDeadlineAt") is not None, customer)
    expect(403, path + "/approve", method="PATCH", token=customer)
    expect(200, path + "/approve", method="PATCH", token=staff)
    return poll(path, lambda booking: booking["status"] == "Đã xác nhận", customer)


def run(verify_notices):
    expect(401,"/api/bookings")
    expect(401,"/api/bookings",token="invalid")
    expect(403,"/api/rooms/admin/hotels",token=customer)
    expect(403,"/api/auth/internal/actors/1")
    print("PASS authentication filter, role authorization, and internal endpoint protection")

    bad_email = expect(400, "/api/auth/login", method="POST", data={"email": "invalid"})
    assert bad_email["code"] == "INVALID_INPUT"
    assert any(issue["field"] == "email" for issue in bad_email["details"])
    bad_guest = expect(400, "/api/bookings", method="POST", token=customer,
                       headers={"Idempotency-Key": str(uuid.uuid4())},
                       data={"hotelId": 9101, "checkIn": "2026-12-20", "checkOut": "2026-12-22",
                             "slots": [{"slotId": "1", "roomTypeId": 9111,
                                        "guests": [{"name": "", "documentId": "sample"}]}]})
    assert bad_guest["code"] == "INVALID_INPUT"
    assert any(issue["field"] == "slots[0].guests[0].name" for issue in bad_guest["details"])
    print("PASS shared validation errors and nested booking field paths")

    start = datetime.date.today() + datetime.timedelta(days=5)
    check_in = start.isoformat()
    check_out = (start + datetime.timedelta(days=2)).isoformat()
    query = urllib.parse.urlencode({"city":"Đà Nẵng","checkIn":check_in,"checkOut":check_out})
    rows = expect(200, "/api/rooms?" + query)["items"]
    assert any(hotel["id"] == 9101 for hotel in rows), rows
    filters = urllib.parse.urlencode({"amenity": "Hồ bơi","guests": 3,"minPrice": 0,"maxPrice": 4_000_000})
    filtered = expect(200, "/api/rooms?"+query+"&"+filters)
    assert [hotel["id"] for hotel in filtered["items"]] == [9101]
    assert all(item["capacity"] >= 3 for item in filtered["items"][0]["types"])
    print("PASS search with real MySQL availability")

    order = payload([9111,9111,9112], check_in, check_out)
    headers = {"Idempotency-Key": str(uuid.uuid4())}
    created = expect(202,"/api/bookings",method="POST",data=order,token=customer,headers=headers)
    path = "/api/bookings/" + str(created["id"])
    assert created["status"] == "Đang chờ nhân viên xác nhận" and "statusLabel" not in created
    assert created["allocation"]["state"] == "HELD" and "stateLabel" not in created["allocation"]
    assert len({room["roomId"] for room in created["allocation"]["rooms"]}) == 3
    same = expect(202,"/api/bookings",method="POST",data=order,token=customer,headers=headers)
    assert same["id"] == created["id"]
    detail = approve_order(path)
    assert detail["id"] == created["id"] and detail["status"] == "Đã xác nhận"
    assert "statusLabel" not in detail and "stateLabel" not in detail["allocation"]
    listing = expect(200,"/api/bookings?status=CONFIRMED&size=1",token=customer)
    assert listing["total"]>=1 and len(listing["items"])==1 and listing["items"][0]["total"]>0
    assert listing["items"][0]["status"] == "Đã xác nhận" and "statusLabel" not in listing["items"][0]
    localized_query = urllib.parse.urlencode({"status": "Đã xác nhận", "size": 1})
    assert expect(200,"/api/bookings?"+localized_query,token=customer) == listing
    long_label = urllib.parse.urlencode({"status": "Đang giải phóng phòng giữ chỗ", "size": 1})
    expect(200,"/api/bookings?"+long_label,token=customer)
    assert expect(400,"/api/bookings?status=NONEXISTENT_STATUS",token=customer)["code"] == "INVALID_INPUT"
    expect(200,"/api/bookings/documents/"+order["slots"][0]["guests"][0]["documentId"],token=customer,raw=True)
    print("PASS mixed-room booking, idempotent retry, and private document retrieval")

    insufficient = payload([9111,9111,9112], check_in, check_out)
    failure = expect(409,"/api/bookings",method="POST",data=insufficient,token=customer,headers={"Idempotency-Key":str(uuid.uuid4())})
    assert failure["code"]=="INSUFFICIENT_ROOMS" and failure["details"][0]["roomTypeId"]==9111
    print("PASS inventory shortage rejects the full order")

    new_in=(start + datetime.timedelta(days=1)).isoformat()
    new_out=(start + datetime.timedelta(days=3)).isoformat()
    changed=expect(200,path+"/dates",method="PATCH",data={"checkIn":new_in,"checkOut":new_out},token=customer)
    assert changed["checkIn"]==new_in and changed["checkOut"]==new_out
    assert changed["status"] == "Đã xác nhận" and "statusLabel" not in changed
    print("PASS overlapping date change")

    with concurrent.futures.ThreadPoolExecutor(2) as executor:
        replies = list(executor.map(lambda _: api(path+"/cancel",method="PATCH",token=customer), range(2)))
    assert all(code in {200, 202} for code, _ in replies), replies
    cancelled = expect(200,path+"/cancel",method="PATCH",token=customer)
    assert cancelled["status"] == "Đã hủy" and "statusLabel" not in cancelled
    assert {"Đang chờ nhân viên xác nhận", "Đã xác nhận", "Đang đổi ngày lưu trú", "Đang xử lý hủy", "Đã hủy"} <= {
        event["status"] for event in cancelled["history"]}
    assert all("statusLabel" not in event for event in cancelled["history"])
    states = [event["status"] for event in cancelled["history"]]
    assert states.count("Đang xử lý hủy") == states.count("Đã hủy") == 1, states
    replay = expect(200,"/api/bookings",method="POST",data=order,token=customer,headers=headers)
    assert replay["id"] == created["id"] and replay["status"] == "Đã hủy"
    different = {**order, "checkIn": new_in}
    changed_key = expect(409,"/api/bookings",method="POST",data=different,token=customer,headers=headers)
    assert changed_key["code"] == "IDEMPOTENCY_KEY_REUSED"
    restored=expect(200,"/api/rooms?"+query)["items"]
    assert restored==rows
    print("PASS simultaneous cancellation, terminal create replay, and restored inventory")

    reuse_order = payload([9111], check_in, check_out)
    missing_hotel = {**reuse_order, "hotelId": 2**63 - 1}
    missing_key = {"Idempotency-Key": str(uuid.uuid4())}
    for _ in range(2):
        missing = expect(404,"/api/bookings",method="POST",data=missing_hotel,token=customer,headers=missing_key)
        assert missing["code"] == "NOT_FOUND", missing
    reused = expect(202,"/api/bookings",method="POST",data=reuse_order,token=customer,
                    headers={"Idempotency-Key": str(uuid.uuid4())})
    approve_order("/api/bookings/"+str(reused["id"]))
    expect(200,"/api/bookings/"+str(reused["id"])+"/cancel",method="PATCH",token=customer)
    print("PASS unknown hotel is terminal and leaves uploaded documents available for a valid new booking")

    next_start=(start + datetime.timedelta(days=7)).isoformat()
    next_end=(start + datetime.timedelta(days=9)).isoformat()
    competing=[payload([9112,9112],next_start,next_end) for _ in range(2)]
    with concurrent.futures.ThreadPoolExecutor(2) as executor:
        results=list(executor.map(lambda data: api("/api/bookings",method="POST",data=data,token=customer,
                                                  headers={"Idempotency-Key":str(uuid.uuid4())}),competing))
    assert sorted(code for code,_ in results)==[202,409], results
    winner=next(item for code,item in results if code==202)
    approve_order("/api/bookings/"+str(winner["id"]))
    expect(200,"/api/bookings/"+str(winner["id"])+"/cancel",method="PATCH",token=customer)
    print("PASS concurrent contention: one booking, one shortage")

    if verify_notices:
        notices = poll("/api/notifications",lambda items: {f"Đã xác nhận đặt phòng #{created['id']}",f"Đã hủy đặt phòng #{created['id']}"} <=
                       {item["message"] for item in items}, customer)
        notice = next(item for item in notices if item["message"]==f"Đã hủy đặt phòng #{created['id']}")
        read_path = f"/api/notifications/{notice['id']}/read"
        read_at = expect(200,read_path,method="PATCH",token=customer)["readAt"]
        assert expect(200,read_path,method="PATCH",token=customer)["readAt"] == read_at
        assert any(item["id"]==notice["id"] and item["readAt"]==read_at
                   for item in expect(200,"/api/notifications",token=customer))
        print("PASS SNS/SQS/DynamoDB booking and cancellation notification, idempotent read status")


def smtp_accounts(email, cap_email):
    from getpass import getpass

    # Eight non-BMP Unicode code points satisfy the minimum without composition rules.
    password="🙂" * 8
    account={"email":email,"name":"Khách kiểm thử","password":password,"confirmPassword":password}

    def field_error(path, data, field, code="INVALID_INPUT"):
        error = expect(400, path, method="POST", data=data)
        assert error["code"] == code, (path, code)
        assert any(issue["field"] == field and issue["message"] for issue in error["details"]), (path, field)
        return error

    def code_for(subject):
        return getpass(f"OTP [{subject}] trong hộp thư thử nghiệm: ").strip()

    register = "/api/auth/register"
    field_error(register, {**account, "email": "guest@localhost"}, "email")
    field_error(register, {**account, "name": " "}, "name")
    field_error(register, {**account, "password": "🙂" * 7, "confirmPassword": "🙂" * 7}, "password")
    field_error(register, {**account, "password": "🙂" * 19, "confirmPassword": "🙂" * 19}, "password")
    field_error(register, {key: value for key, value in account.items() if key != "confirmPassword"}, "confirmPassword")
    field_error(register, {**account, "confirmPassword": password + "x"}, "confirmPassword")
    assert expect(200,register,method="POST",data=account) == {"sent": True}
    otp=code_for("Xác minh")
    field_error("/api/auth/verify", {"email": email, "code": "12x"}, "code", "OTP_INVALID")
    field_error("/api/auth/verify", {"email": email, "code": "000000" if otp!="000000" else "000001"}, "code", "OTP_INVALID")
    other=expect(200,"/api/auth/verify",method="POST",data={"email":email,"code":otp})["token"]
    private_id=document()
    expect(404,"/api/bookings/documents/"+private_id,token=other)
    notices=expect(200,"/api/notifications",token=customer)
    expect(404,"/api/notifications/"+notices[0]["id"]+"/read",method="PATCH",token=other)
    forgot = "/api/auth/forgot"
    assert expect(200,forgot,method="POST",data={"email":f"unknown-{uuid.uuid4().hex}@stayviet.test"}) == {"sent": True}
    assert expect(200,forgot,method="POST",data={"email":email}) == {"sent": True}
    reset=code_for("Đặt lại")
    new_password="🙂" * 18  # exactly 72 UTF-8 bytes
    reset_data={"email":email,"password":new_password,"code":reset}
    field_error("/api/auth/reset", reset_data, "confirmPassword")
    field_error("/api/auth/reset", {**reset_data, "confirmPassword": new_password + "x"}, "confirmPassword")
    field_error("/api/auth/reset", {**reset_data, "confirmPassword": new_password, "code": "12x"}, "code", "OTP_INVALID")
    assert expect(200,"/api/auth/reset",method="POST",data={**reset_data, "confirmPassword": new_password}) == {"updated": True}
    expect(401,"/api/auth/login",method="POST",data={"email":email,"password":password})
    expect(200,"/api/auth/login",method="POST",data={"email":email,"password":new_password})

    capped_email=cap_email
    assert expect(200,register,method="POST",data={**account, "email": capped_email}) == {"sent": True}
    for _ in range(5):
        field_error("/api/auth/verify", {"email": capped_email, "code": "12x"}, "code", "OTP_INVALID")
    field_error("/api/auth/verify", {"email": capped_email, "code": "000000"}, "code", "OTP_EXPIRED")
    print("PASS SMTP registration/reset, confirmation, Unicode limits, OTP cap, and cross-account access denial")


if __name__ == "__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base")
    parser.add_argument("--verify-notices",action="store_true")
    parser.add_argument("--demo",action="store_true",help="Use the local demo credentials.")
    parser.add_argument("--smtp-account-test", nargs=2, metavar=("NEW_TEST_EMAIL", "OTP_CAP_TEST_EMAIL"),
                        help="Send real SMTP messages to two unused test addresses you control.")
    args=parser.parse_args()
    settings={}
    if args.demo:
        settings=dict(line.split("=",1) for line in (Path(__file__).resolve().parents[1]/".env")
                      .read_text(encoding="utf-8-sig").splitlines() if "=" in line and not line.lstrip().startswith("#"))
    base=(args.base or "http://127.0.0.1:"+settings.get("FRONTEND_PORT","3000")).rstrip("/")
    credentials=({"email":"guest@stayviet.test","password":settings["HOTEL_DEMO_CUSTOMER_PASSWORD"]} if args.demo else {
        "email":os.environ["HOTEL_LOCAL_CUSTOMER_EMAIL"],"password":os.environ["HOTEL_LOCAL_CUSTOMER_PASSWORD"]})
    session=expect(200,"/api/auth/login",method="POST",data={**credentials})
    assert session["user"]["role"] == "CUSTOMER" and "roleLabel" not in session["user"]
    customer=session["token"]
    if args.demo:
        staff_email = f"smoke-staff-{uuid.uuid4().hex[:12]}@stayviet.test"
        subprocess.run(["docker", "compose", "-f", "compose.local.yaml", "--profile", "demo",
                        "exec", "-T", "demo-mysql", "sh", "-c",
                        'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -u "$MYSQL_USER" user_db'],
                       input=f"INSERT INTO users(email,name,password_hash,verified,role,hotel_id) "
                             f"SELECT '{staff_email}','Smoke staff',password_hash,TRUE,'STAFF',9101 "
                             f"FROM users WHERE email='guest@stayviet.test';", text=True, check=True)
        staff_password = credentials["password"]
    else:
        staff_email = os.environ["HOTEL_SMOKE_STAFF_EMAIL"]
        staff_password = os.environ["HOTEL_SMOKE_STAFF_PASSWORD"]
    staff = expect(200, "/api/auth/login", method="POST",
                   data={"email": staff_email, "password": staff_password})["token"]
    run(args.verify_notices or args.demo)
    if args.smtp_account_test:
        smtp_accounts(*args.smtp_account_test)
