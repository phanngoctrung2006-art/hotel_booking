"""Anonymous HTTP API HTTPS smoke. No AWS SDK, secrets, redirects, or resource changes."""
import argparse
import datetime as dt
from html.parser import HTMLParser
import json
import re
import sys
import urllib.error
import urllib.parse
import urllib.request

ORIGIN=re.compile(r"https://[a-z0-9]{10,32}\.execute-api\.us-east-1\.amazonaws\.com")

class Stop(RuntimeError):
    pass

def need(ok,msg):
    if not ok:raise Stop(msg)

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,req,fp,code,msg,headers,newurl):
        return None

class Links(HTMLParser):
    def __init__(self):
        super().__init__();self.static=[]
    def handle_starttag(self,tag,attrs):
        for key,value in attrs:
            if key in ("src","href") and value and value.startswith("/_next/static/"):
                self.static.append(value)

def validate_origin(origin):
    clean=origin.rstrip("/")
    need(ORIGIN.fullmatch(clean),"Use the approved generated HTTPS API Gateway origin in us-east-1; no path, HTTP, or proxy.")
    return clean

def request(client,origin,path,code,*,data=None):
    need(path.startswith("/") and not path.startswith("//"),"Invalid route.")
    req=urllib.request.Request(origin+path,data=data,headers={"Content-Type":"application/json"} if data else {})
    try:
        result=client.open(req,timeout=20)
    except urllib.error.HTTPError as err:
        result=err
    with result:
        need(result.status==code,f"{req.get_method()} {urllib.parse.urlsplit(path).path}: HTTP {result.status}, expected {code}.")
        body=result.read(2_000_001)
        need(len(body)<=2_000_000,"Response exceeds anonymous probe limit.")
        return result.headers.get("Content-Type","").split(";")[0].lower(),body

def json_body(value):
    mime,raw=value
    need(mime=="application/json" or mime.endswith("+json"),"Expected JSON, not the Next.js page or a fallback.")
    return json.loads(raw)

def run(origin,client):
    mime,home=request(client,origin,"/",200)
    need(mime=="text/html" and home,"Expected a real Next.js homepage.")
    parser=Links();parser.feed(home.decode("utf8"))
    need(parser.static,"Homepage missing Next.js static references.")
    kind,_=request(client,origin,parser.static[0],200)
    need(kind and kind!="text/html","Static resource unexpectedly returned the homepage.")
    destinations=json_body(request(client,origin,"/api/rooms/destinations",200))
    amenities=json_body(request(client,origin,"/api/rooms/amenities",200))
    need(isinstance(destinations,list) and len(destinations)==12 and all(isinstance(x,str) for x in destinations),
         "Expected 12 demo destinations.")
    need(isinstance(amenities,list) and len(amenities)==5 and all(isinstance(x,str) for x in amenities),
         "Expected 5 demo amenity labels.")
    day=dt.datetime.now(dt.timezone(dt.timedelta(hours=7))).date()+dt.timedelta(days=5)
    route="/api/rooms?"+urllib.parse.urlencode({"city":"Đà Nẵng","hotelId":9101,"checkIn":day.isoformat(),
                                               "checkOut":(day+dt.timedelta(days=1)).isoformat()})
    data=json_body(request(client,origin,route,200))
    need(isinstance(data,dict) and data.get("total")==1 and [x.get("id") for x in data.get("items",[])]==[9101],
         "Expected exactly the approved city/date/ID demo result.")
    body=b'{"email":"aws-smoke-no-account@example.invalid","password":"invalid-smoke-input"}'
    request(client,origin,"/api/auth/login",401,data=body)
    request(client,origin,"/api/bookings",401)
    request(client,origin,"/api/notifications",401)
    for path in ("/internal","/actuator/health","/api/auth/internal","/api/not-a-service"):
        mime,body=request(client,origin,path,404)
        need(mime=="text/plain" and body.strip()==b"Not found","Expected private edge fixed deny.")
    print("PASS HTTPS home/static, Room seed and query, invalid login and unauthorized booking/notification, and private/unknown routes denied.")
    print("Not tested: valid login/Google, bookings, document upload, notification delivery, or SMTP.")

def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument("--origin",required=True)
    origin=validate_origin(p.parse_args().origin)
    run(origin,urllib.request.build_opener(urllib.request.ProxyHandler({}),NoRedirect()))

if __name__=="__main__":
    try:main()
    except (Stop,urllib.error.URLError,ValueError,KeyError,TypeError,AttributeError) as e:
        print("STOP:",str(e) if isinstance(e,Stop) else type(e).__name__,file=sys.stderr);sys.exit(2)
