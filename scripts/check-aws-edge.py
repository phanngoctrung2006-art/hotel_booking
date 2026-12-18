"""Read-only/static preflight for the proposed StayViet HTTPS edge. No AWS writes."""
import argparse
import json
import os
from pathlib import Path
import re
import sys

REGION="us-east-1"
BACKENDS=("User","Room","Booking","Notification")
BL={k+"TargetGroupArn":8081+i for i,k in enumerate(BACKENDS)}
ID=re.compile(r"[0-9]{12}")
SG=re.compile(r"sg-[0-9a-f]{8,17}")
SUB=re.compile(r"subnet-[0-9a-f]{8,17}")
VPC=re.compile(r"vpc-[0-9a-f]{8,17}")
FIELDS={"EnableEdge","VpcId","VpcLinkSubnetIds","InternalAlbArn","InternalAlbSecurityGroupId",
        "FrontendTaskSecurityGroupId","FrontendPort","OwnerTag",*BL}
REQUIRED=FIELDS-{"EnableEdge","FrontendPort","OwnerTag"}
class Stop(RuntimeError):pass
def require(x,msg):
    if not x:raise Stop(msg)
def params(path,acct):
    raw=json.loads(Path(path).read_text(encoding="utf-8-sig"))
    if isinstance(raw,list):
        require(all(isinstance(x,dict) and set(x)=={"ParameterKey","ParameterValue"} for x in raw),
                "Use literal CloudFormation ParameterKey/ParameterValue rows only.")
        p={x["ParameterKey"]:x["ParameterValue"] for x in raw}
        require(len(p)==len(raw),"Duplicate parameter keys.")
    else:p=raw
    require(isinstance(p,dict) and REQUIRED<=set(p)<=FIELDS and all(isinstance(v,str) for v in p.values()),
            "Required edge parameter map was missing fields or contains unknown/non-string values.")
    p={**{"EnableEdge":"false","FrontendPort":"3000","OwnerTag":"PhanNgocTrung-24110366"},**p}
    require(p["EnableEdge"] in ("false","true") and p["OwnerTag"].strip(),"Check explicit edge opt-in and Owner.")
    require(p["FrontendPort"].isdigit() and 1<=int(p["FrontendPort"])<=65535,"Invalid frontend port.")
    subs=p["VpcLinkSubnetIds"].split(",")
    require(2<=len(subs)==len(set(subs)) and all(SUB.fullmatch(s) for s in subs),"Provide distinct valid subnet IDs.")
    require(VPC.fullmatch(p["VpcId"]) and all(SG.fullmatch(p[x]) for x in ("InternalAlbSecurityGroupId","FrontendTaskSecurityGroupId")),
            "Invalid VPC or security group ID.")
    require(p["InternalAlbSecurityGroupId"]!=p["FrontendTaskSecurityGroupId"],"Distinct ALB and frontend SG required.")
    prefix=rf"arn:aws:elasticloadbalancing:{REGION}:{acct}:"
    require(re.fullmatch(prefix+r"loadbalancer/app/[A-Za-z0-9-]+/[0-9a-f]+",p["InternalAlbArn"]),"Internal ALB ARN is outside exact region/account.")
    require(len({p[k] for k in BL})==4 and all(re.fullmatch(prefix+r"targetgroup/[A-Za-z0-9-]+/[0-9a-f]+",p[k]) for k in BL),
            "Four distinct expected regional backend TG ARNs required.")
    return p,subs

def matches(permission,port,group=None):
    proto=permission["IpProtocol"]
    qualifies=proto=="-1" or (proto in ("tcp","6") and permission.get("FromPort",65536)<=port<=permission.get("ToPort",-1))
    return qualifies and (group is None or any(x.get("GroupId")==group for x in permission.get("UserIdGroupPairs",[])))

def online(a,p,subs):
    for k in tuple(os.environ):
        if k=="AWS_ENDPOINT_URL" or k.startswith("AWS_ENDPOINT_URL_"):
            os.environ.pop(k,None)
    os.environ["AWS_EC2_METADATA_DISABLED"]="true"
    try:import boto3
    except ImportError:raise Stop("Official boto3 not available in this environment; static preflight remains usable.") from None
    session=boto3.Session(profile_name=a.profile,region_name=REGION)
    from botocore.config import Config
    from botocore.exceptions import BotoCoreError,ClientError
    c=Config(connect_timeout=5,read_timeout=12,retries={"max_attempts":1})
    def svc(n,hostname=None):
        return session.client(n,endpoint_url=f"https://{hostname or n}.{REGION}.amazonaws.com",config=c)
    def call(f,**kwargs):
        try:return f(**kwargs)
        except (BotoCoreError,ClientError) as e:
            err=e.response.get("Error",{}).get("Code","Unknown") if isinstance(e,ClientError) else type(e).__name__
            require(False,f"Read-only discovery blocked at {f.__name__} ({re.sub('[^A-Za-z0-9_.]','',err)}).")
    who=call(svc("sts").get_caller_identity)
    require(who["Account"]==a.expected_account and re.fullmatch(rf"arn:aws:sts::{a.expected_account}:(assumed-role|federated-user)/.+",who["Arn"]),
            "Live STS did not match the exact temporary AWS Academy account.")
    ec2=svc("ec2");elb=svc("elbv2","elasticloadbalancing");ecs=svc("ecs")
    arn=p["InternalAlbArn"];vpc=p["VpcId"];asg=p["InternalAlbSecurityGroupId"];fsg=p["FrontendTaskSecurityGroupId"];port=int(p["FrontendPort"])
    albs=call(elb.describe_load_balancers,LoadBalancerArns=[arn])["LoadBalancers"]
    require(len(albs)==1 and albs[0]["Scheme"]=="internal" and albs[0]["Type"]=="application" and
            albs[0]["VpcId"]==vpc and albs[0]["State"]["Code"]=="active" and set(albs[0]["SecurityGroups"])=={asg},
            "Existing internal ALB is not active in this VPC with exactly the expected ALB SG.")
    marker=None
    while True:
        page=call(elb.describe_listeners,LoadBalancerArn=arn,**({"Marker":marker} if marker else {}))
        require(not any(l["Port"]==8080 for l in page["Listeners"]),"Existing ALB listener 8080 is not free; never replace it.")
        marker=page.get("NextMarker")
        if not marker:break
    tgs=call(elb.describe_target_groups,TargetGroupArns=[p[k] for k in BL])["TargetGroups"]
    by={x["TargetGroupArn"]:x for x in tgs}
    require(len(by)==4 and all(p[k] in by and by[p[k]]["VpcId"]==vpc and by[p[k]]["Port"]==portnum
            and by[p[k]]["TargetType"]=="ip" and by[p[k]]["Protocol"]=="HTTP" and by[p[k]]["LoadBalancerArns"]==[arn]
            for k,portnum in BL.items()),"Backend TG identity, port, VPC or ALB association differs from the design.")
    sub_rows=call(ec2.describe_subnets,SubnetIds=subs)["Subnets"]
    active_zones={x["ZoneName"] for x in albs[0]["AvailabilityZones"]}
    require(len(sub_rows)==len(subs) and all(x["VpcId"]==vpc and x["State"]=="available" and
            x["AvailabilityZone"] in active_zones and x["AvailableIpAddressCount"]>=2 and not x["MapPublicIpOnLaunch"] for x in sub_rows)
            and len({x["AvailabilityZone"] for x in sub_rows})>=2,
            "VPC Link subnets are not private app subnets with spare IPs across active ALB zones.")
    rt=call(ec2.describe_route_tables,Filters=[{"Name":"vpc-id","Values":[vpc]}])["RouteTables"]
    for sub in subs:
        match=[r for r in rt if any(x.get("SubnetId")==sub and x.get("AssociationState",{}).get("State","associated")=="associated"
                                    for x in r.get("Associations",[]))]
        use=match or [r for r in rt if any(x.get("Main") for x in r.get("Associations",[]))]
        require(len(use)==1 and not any(x.get("GatewayId","").startswith("igw-") and x.get("State")=="active"
                for x in use[0]["Routes"]),"A selected VPC Link subnet has a public IGW route or ambiguous route table.")
    sgs=call(ec2.describe_security_groups,GroupIds=[asg,fsg])["SecurityGroups"]
    g={x["GroupId"]:x for x in sgs}
    require(set(g)=={asg,fsg} and all(x["VpcId"]==vpc for x in sgs),"Security group VPC mismatch.")
    require(not any(matches(x,8080) for x in g[asg].get("IpPermissions",[])),
            "Pre-existing ingress to ALB 8080; stop and compare scope before creating.")
    require(not any(matches(x,port,fsg) for x in g[asg].get("IpPermissionsEgress",[])) and
            not any(matches(x,port,asg) for x in g[fsg].get("IpPermissions",[])),
            "Existing frontend/ALB port rule overlaps proposed stack; verify and do not duplicate.")
    if a.cluster or a.frontend:
        require(a.cluster and a.frontend,"Supply the existing cluster and frontend service together.")
        response=call(ecs.describe_services,cluster=a.cluster,services=[a.frontend])
        require(not response.get("failures") and len(response["services"])==1,"Existing frontend service not uniquely verified.")
        front=response["services"][0]
        require(front["status"]=="ACTIVE" and front.get("deploymentController",{}).get("type")=="ECS" and
                front.get("desiredCount")==1 and front.get("runningCount")==1 and not front.get("pendingCount") and
                fsg in front.get("networkConfiguration",{}).get("awsvpcConfiguration",{}).get("securityGroups",[]) and
                len(front.get("loadBalancers",[]))==1 and front["loadBalancers"][0]["containerPort"]==port and
                front.get("deploymentConfiguration",{}).get("maximumPercent",0)>=200,
                "Existing frontend must be stable with exactly its public TG, correct SG and port, and ECS rolling replacement headroom.")
        print("Frontend read-only checked: stable 1/1, one existing TG to preserve, container name:",front["loadBalancers"][0]["containerName"])
    print("Account/VPC, current ALB/listener, app subnets, backend target groups and proposed SG edges pass read-only checks.")
    print("Not checked: Lab permissions to create VPC Link, frontend owner stack adoption, future target health, or any deployment.")

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("--parameters",required=True)
    p.add_argument("--expected-account",required=True)
    p.add_argument("--verify-current-lab",action="store_true")
    p.add_argument("--profile");p.add_argument("--cluster");p.add_argument("--frontend")
    a=p.parse_args()
    require(ID.fullmatch(a.expected_account) and a.expected_account!="000000000000","Provide exact 12-digit Lab account.")
    values,subs=params(a.parameters,a.expected_account)
    print("Static parameters valid for the proposed edge. EnableEdge="+values["EnableEdge"]+".")
    if a.verify_current_lab:online(a,values,subs)
    else:print("Static only: no AWS calls.")

if __name__=="__main__":
    try:main()
    except Stop as e:
        print("STOP:",e,file=sys.stderr);sys.exit(2)
    except (OSError,ValueError,TypeError,KeyError) as e:
        print("STOP: invalid local/SDK input",type(e).__name__,file=sys.stderr);sys.exit(2)
