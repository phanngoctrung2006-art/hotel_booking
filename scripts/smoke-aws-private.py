"""StayViet: approved synthetic booking-to-web-notification smoke via a private ALB."""
import argparse
import base64
import datetime as dt
import getpass
import http.client
import ipaddress
import json
import os
import re
import socket
import sys
import time
import urllib.parse
import uuid

PORT = {"user":8081, "room":8082, "booking":8083, "notification":8084}
DATE = dt.timezone(dt.timedelta(hours=7))
ALB = re.compile(r"internal-[a-z0-9-]+\.us-east-1\.elb\.amazonaws\.com")
PRIVATE = tuple(ipaddress.ip_network(x) for x in ("10.0.0.0/8","172.16.0.0/12","192.168.0.0/16"))
# Synthetic one-pixel PNG; never a photo of someone else's documents.
PNG = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADElEQVR4nGNQKk8DAAG+AQDBcwANAAAAAElFTkSuQmCC")
PENDING="Đang chờ nhân viên xác nhận"
CONFIRMED="Đã xác nhận"
CANCELLED="Đã hủy"

class Failed(RuntimeError):
    """Only predetermined non-secret messages."""

def need(ok, msg):
    if not ok:
        raise Failed(msg)

def addresses(name, resolve=socket.getaddrinfo):
    name=name.lower()
    need(ALB.fullmatch(name), "Only a verified internal us-east-1 ALB hostname is accepted.")
    addrs={row[4][0] for row in resolve(name, None, socket.AF_INET, socket.SOCK_STREAM)}
    need(addrs and all(any(ipaddress.ip_address(x) in subnet for subnet in PRIVATE) for x in addrs),
         "All ALB IPv4 addresses must be private RFC1918 addresses.")
    return sorted(addrs)

class API:
    def __init__(self, hostname):
        self.host=hostname.lower()
        self.addr=addresses(self.host)
        self.n=0

    def __call__(self, svc, path, codes=(200,), *, method="GET", token=None, data=None, headers=None):
        need(path.startswith("/") and not path.startswith("//"), "Invalid internal API path.")
        port=PORT[svc]
        h={"Host":f"{self.host}:{port}","Accept":"application/json","Cache-Control":"no-store"}
        if token:
            h["Authorization"]="Bearer "+token
        if headers:
            h.update(headers)
        if isinstance(data,dict):
            data=json.dumps(data).encode("utf-8")
            h["Content-Type"]="application/json; charset=utf-8"
        # Connect to an already validated private address. No redirect handling, proxy, or public fallback.
        conn=http.client.HTTPConnection(self.addr[self.n%len(self.addr)],port,timeout=15)
        self.n+=1
        try:
            conn.request(method,path,body=data,headers=h)
            res=conn.getresponse()
            need(res.status in codes, f"{svc} {method}: HTTP {res.status}; expected {','.join(map(str,codes))}.")
            raw=res.read(2_000_001)
            need(len(raw)<=2_000_000,"Test response exceeds limit.")
            mime=res.getheader("Content-Type","").partition(";")[0].strip().lower()
            is_json=mime=="application/json" or (mime.startswith("application/") and mime.endswith("+json"))
            return res.status,json.loads(raw) if raw and is_json else None
        finally:
            conn.close()

def poll(api,svc,path,predicate,token,seconds):
    until=time.monotonic()+seconds
    while time.monotonic()<until:
        _, d=api(svc,path,token=token)
        if predicate(d):
            return d
        time.sleep(1)
    raise Failed(f"{svc}: expected condition not observed before timeout.")

def read_only(api):
    for svc in PORT:
        _,d=api(svc,"/actuator/health")
        need(isinstance(d,dict) and d.get("status")=="UP",f"{svc}: health response not UP.")
    api("room","/api/rooms/destinations")
    api("booking","/api/bookings",(401,))
    api("notification","/api/notifications",(401,))
    print("PASS four health checks, destinations, and anonymous booking/notification blocked.",flush=True)

def synthetic_email(value,role):
    return isinstance(value,str) and bool(re.fullmatch(r"aws-smoke-"+role+r"-[a-z0-9-]{1,40}@(example\.invalid|stayviet\.test)",value))

def fixture_flags(a, today=None):
    need(a.hotel_id and a.hotel_id>0 and a.room_type and a.room_type>0 and
         a.hotel_name and a.hotel_name.startswith("StayViet AWS Smoke ") and a.city,
         "Use one verified named synthetic fixture hotel, city, ID and room type ID.")
    try:
        start=dt.date.fromisoformat(a.check_in or "")
        end=dt.date.fromisoformat(a.check_out or "")
    except ValueError:
        raise Failed("Use valid future check-in and check-out dates in YYYY-MM-DD.") from None
    today=today or dt.datetime.now(DATE).date()
    need(today+dt.timedelta(days=3)<=start<=today+dt.timedelta(days=60) and end-start==dt.timedelta(days=1),
         "Use exactly one night starting 3 to 60 days in the future (Vietnam time).")
    need(synthetic_email(a.customer_email,"customer") and synthetic_email(a.staff_email,"staff"),
         "Only pre-existing approved aws-smoke-customer-* and aws-smoke-staff-* accounts on example.invalid or stayviet.test.")
    return start,end

def find_fixture(api,a,allow_zero=False):
    query=urllib.parse.urlencode({"city":a.city,"hotelId":a.hotel_id,"checkIn":a.check_in,"checkOut":a.check_out})
    _, table=api("room","/api/rooms?"+query)
    rows=table.get("items",[]) if isinstance(table,dict) else []
    ready=[h for h in rows if h.get("id")==a.hotel_id and h.get("name")==a.hotel_name]
    matched=[t for h in ready for t in h.get("types",[]) if t.get("id")==a.room_type]
    if allow_zero and not matched and (not rows or len(ready)==1):
        return 0
    need(len(ready)==1 and len(matched)==1 and type(matched[0].get("available")) is int and matched[0]["available"]>=1,
         "Expected exact synthetic hotel/room is absent or unavailable.")
    return matched[0]["available"]

def login(api,role,email,pwd,hotel):
    need(bool(pwd),"Missing test account password. Never use a real account password.")
    _,data=api("user","/api/auth/login",method="POST",data={"email":email,"password":pwd})
    who=data.get("user",{}) if isinstance(data,dict) else {}
    need(who.get("email")==email and who.get("role")==role and
         (role!="STAFF" or who.get("hotelId")==hotel),"Unexpected synthetic account role or hotel scope.")
    token=data.get("token")
    need(isinstance(token,str) and token,"Expected a session token.")
    return token

def document(api,token):
    boundary=uuid.uuid4().hex
    prefix=(f'--{boundary}\r\nContent-Disposition: form-data; name="type"\r\n\r\nCCCD\r\n'
            f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="smoke-only.png"\r\n'
            'Content-Type: image/png\r\n\r\n').encode()
    body=prefix+PNG+f"\r\n--{boundary}--\r\n".encode()
    _,response=api("booking","/api/bookings/documents",method="POST",token=token,data=body,
                   headers={"Content-Type":f"multipart/form-data; boundary={boundary}"})
    key=response.get("id")
    need(isinstance(key,str) and key,"GuestDocument upload did not return an ID.")
    return key

def with_status(status):
    return lambda x:isinstance(x,dict) and x.get("status")==status and "statusLabel" not in x

def notice_titles(book):
    return {f"Đã xác nhận đặt phòng #{book}",f"Đã hủy đặt phòng #{book}"}

def has_notices(items, wanted):
    return isinstance(items,list) and {r.get("title") for r in items if isinstance(r,dict)}>=wanted

def transaction(api,a,passwords):
    fixture_flags(a)
    available_before=find_fixture(api,a)
    customer=login(api,"CUSTOMER",a.customer_email,passwords[0],a.hotel_id)
    staff=login(api,"STAFF",a.staff_email,passwords[1],a.hotel_id)
    _,before=api("notification","/api/notifications",token=customer)
    need(isinstance(before,list),"Expected synthetic account notification list.")
    print("PASS exact fixture and scoped customer/staff authentication.",flush=True)
    doc=document(api,customer)
    order={"hotelId":a.hotel_id,"checkIn":a.check_in,"checkOut":a.check_out,
           "slots":[{"slotId":"1","roomTypeId":a.room_type,
                     "guests":[{"name":"StayViet AWS Smoke Guest","documentId":doc}]}]}
    key=str(uuid.uuid4())
    path=None
    cleanup_verified=False
    try:
        try:
            _,first=api("booking","/api/bookings",(202,),method="POST",token=customer,data=order,
                         headers={"Idempotency-Key":key})
        except (OSError,http.client.HTTPException):
            # Only one retry; the same idempotency key and payload prevent ambiguous duplicates.
            _,first=api("booking","/api/bookings",(202,),method="POST",token=customer,data=order,
                         headers={"Idempotency-Key":key})
        book=first.get("id")
        need(type(book) is int and book>0,"Booking creation yielded an unexpected ID.")
        need(first.get("hotelId")==a.hotel_id,"Booking did not echo the intended synthetic hotel; do not cancel an unverified record.")
        path=f"/api/bookings/{book}"
        print(f"Synthetic booking ID: {book}",flush=True)
        need(with_status(PENDING)(first) and first.get("allocation",{}).get("state")=="HELD",
             "Booking did not reach the expected HELD/pending approval state.")
        need(find_fixture(api,a,allow_zero=True)==available_before-1,"Synthetic inventory did not decrease by exactly one during the hold.")
        poll(api,"booking",path,lambda x:with_status(PENDING)(x) and bool(x.get("approvalDeadlineAt")),customer,a.wait)
        api("booking",path+"/approve",(403,),method="PATCH",token=customer)
        api("booking",path+"/approve",method="PATCH",token=staff)
        approved=poll(api,"booking",path,with_status(CONFIRMED),customer,a.wait)
        need(approved.get("allocation",{}).get("state")=="BOOKED","Confirmed booking lacks BOOKED allocation.")
        print("PASS one-room booking, customer denied approval, scoped staff approved, Vietnamese status.",flush=True)
        api("booking",path+"/cancel",(200,202),method="PATCH",token=customer)
        poll(api,"booking",path,with_status(CANCELLED),customer,a.wait)
        cleanup_verified=True
        need(find_fixture(api,a)==available_before,"Synthetic inventory did not return to its baseline after cancellation.")
        print("PASS cancellation; exactly one room restored to baseline availability.",flush=True)
        if a.expect_web_notifications:
            wanted=notice_titles(book)
            need(not any(isinstance(r,dict) and r.get("title") in wanted for r in before),
                 "Test fixture had overlapping notifications before the run.")
            poll(api,"notification","/api/notifications",lambda rows:has_notices(rows,wanted),customer,a.wait)
            print("PASS fresh booking-confirmed and booking-cancelled web notifications matched exact booking ID.",flush=True)
        else:
            print("NOT CHECKED web notification delivery (explicit booking-only mode).",flush=True)
    finally:
        if path and not cleanup_verified:
            try:
                api("booking",path+"/cancel",(200,202),method="PATCH",token=customer)
                poll(api,"booking",path,with_status(CANCELLED),customer, min(a.wait,45))
                print("CLEANUP cancelled the test booking after the failure.",flush=True)
            except (Failed,OSError,http.client.HTTPException,ValueError):
                print("CLEANUP UNVERIFIED: inspect and cancel only the reported synthetic booking.",file=sys.stderr,flush=True)
        if not path:
            print("No safely matched booking ID; inspect the fixture and uploaded synthetic document before retrying.",file=sys.stderr,flush=True)
    print("Not tested: public frontend/HTTPS or real SMTP delivery.",flush=True)

def args():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--internal-alb",required=True,help="Verified internal regional ALB host, without scheme or port.")
    p.add_argument("--run-synthetic-booking",action="store_true",help="Opt in to one test booking, approve and cancel. Default is read-only checks.")
    for key in ("hotel-name","city","check-in","check-out","customer-email","staff-email"):
        p.add_argument("--"+key)
    p.add_argument("--hotel-id",type=int);p.add_argument("--room-type",type=int)
    p.add_argument("--wait",type=int,default=70)
    p.add_argument("--expect-web-notifications",action="store_true",help="Fail unless this booking produces both web notifications; requires live publisher.")
    p.add_argument("--fixture-passwords-injected",action="store_true",help="Use only preconfigured ECS secret injection for the two dedicated disposable test passwords.")
    a=p.parse_args()
    need(5<=a.wait<=120,"Use a bounded poll timeout (5–120 seconds).")
    need(a.run_synthetic_booking or not (a.expect_web_notifications or a.fixture_passwords_injected),
         "Notification and password options require an explicitly selected synthetic booking.")
    return a

def passwords(a):
    if a.fixture_passwords_injected:
        return (os.environ.get("STAYVIET_AWS_SMOKE_CUSTOMER_PASSWORD",""),os.environ.get("STAYVIET_AWS_SMOKE_STAFF_PASSWORD",""))
    need(sys.stdin.isatty() and sys.stderr.isatty(),"Use an interactive terminal inside VPC or verified secret injection.")
    return (getpass.getpass("Temporary synthetic customer password (hidden): "),
            getpass.getpass("Temporary synthetic staff password (hidden): "))

def main():
    a=args()
    if a.run_synthetic_booking:
        fixture_flags(a)
    api=API(a.internal_alb)
    read_only(api)
    if a.run_synthetic_booking:
        transaction(api,a,passwords(a))
    else:
        print("Read-only run. No login, booking, document upload, or SMTP.")

if __name__=="__main__":
    try:
        main()
    except Failed as e:
        print("STOP:",e,file=sys.stderr);sys.exit(2)
    except (OSError,http.client.HTTPException,ValueError,TypeError,KeyError,AttributeError) as e:
        print(f"STOP: application/network response invalid ({type(e).__name__}); no sensitive data printed.",file=sys.stderr)
        sys.exit(2)
