# StayViet: private frontend fallback

This is a fallback for an authorized client already inside the VPC. It does not replace the HTTPS gateway: if that gateway works, use its existing target group and listener instead. This listener uses a different port, **8090**. The template does not create a tunnel, public URL, or TLS certificate.

## Preflight

- In the Learner Lab `us-east-1`, verify that the existing backend ALB is **internal** and has **no listener on TCP 8090**. Do not use the public ALB, the Gateway listener on 8080, or the public Room target group.
- Use foundation Outputs `Vpc`, `Week2InternalAlbDns`, and `FrontendSg` as a cross-check. From Resources read the ARNs of `Week2InternalAlb` and `Week2{User,Room,Booking,Notification}InternalTargets` plus the ID of `Week2InternalAlbSg`. Compare the frontend SG and port with the actual ECS task's networking and task definition. Verify that all four backend target groups belong to that internal ALB.
- Choose **one** trusted client SG in the same VPC. For a dedicated existing SG, use `CreateDedicatedProbeSecurityGroup=false` and set `TrustedClientSecurityGroupId`. Otherwise use `CreateDedicatedProbeSecurityGroup=true` with a blank ID; the stack creates one with **no ingress** and only TCP 8090 egress to the existing internal ALB. Both modes expose `PrivateFrontendProbeSecurityGroupId`. Do not use the public ALB SG, frontend SG, backend service SG, default SG, or CIDR-based ingress.
- The dedicated SG does not by itself start an ECS task: the authorized runner still needs its existing separately approved ECR/image-pull and CloudWatch Logs/SSM egress path. AWS unions security-group permissions when several SGs are attached, so verify all assigned SGs before testing. Do not add broad egress or create a tunnel as part of this change. Detach the created SG from the runner before stack deletion.
- Verify the ALB SG set has no other ingress covering 8090 and inspect the exact SG rule pairs. The live HTTPS edge might already own internal ALB egress to frontend:3000 and frontend ingress from that ALB. Use `ReuseExistingFrontendSgRules=true` only if **both** exact rules exist and are owned by an identified stack that will retain them. The fallback never adopts those rules. Do not remove the existing edge stack/rules while the fallback uses them: retire the fallback first, or plan explicit transfer/recreation and reconfirm connectivity in a separate change. If neither rule exists, keep `false` to create both. If just one exists or ownership cannot be verified, stop and reconcile; do not try an update that adds a duplicate.
- Save the existing frontend target-group list and original backend desired counts. Confirm the frontend uses ECS rolling/Fargate, and the owner stack supports adding another target group without replacement.

## Apply only after approval

1. Create a Change Set for `infra/stayviet-private-frontend.yaml`, passing `EnablePrivateFrontend=true`, the four backend ARNs and the VPC/SG inputs above. The default is `false`. Review Add-only changes. Never change or replace the public listener, existing backend listeners, their target groups, or ECS task/networking.
2. After the stack creates, take the **fallback stack's** `PrivateFrontendTargetGroupArn`, not the similarly named output of the HTTPS edge from Outputs; add it to the **frontend owner stack's** full load-balancer list, preserving the public target group, container name, port, task definition, and count. This triggers a rolling deployment. Wait for both frontend target groups to be healthy. No new frontend image or runtime rewrites are needed, because the internal listener routes APIs itself.
3. The in-VPC origin is `http://<Week2InternalAlbDns>:8090`. From the preapproved in-VPC smoke runner, use the status checks below. A private HTTP origin is NOT a public secure URL. For laptop browser access, an existing approved private transport (e.g. SSM managed node port forward to the same internal ALB:8090) is required. Do not send real credentials over the internet or create an unapproved tunnel.
4. If all four app APIs are being tested, verify all relevant targets are healthy. Test with only synthetic fixtures and use separate approval for write tests. Restore the exact prior counts. For rollback, remove the fallback target-group mapping from the frontend owner stack, confirm the original public site and catalog, then remove/disable only the fallback stack.

## Anonymous probe

For the corresponding Python 3.9+ smoke (GET only, verifies application JSON rather than fallback statuses):

```sh
python3 scripts/check-stayviet-same-origin.py --origin "http://<Week2InternalAlbDns>:8090"
```

For an already deployed HTTPS Gateway, pass its actual `https://...execute-api.us-east-1.amazonaws.com` origin instead; do not create the fallback solely to run the script.

Run from the authorized client **inside the VPC**, passing the exact internal DNS from the verified foundation Output as the first argument. No tokens, real credentials, redirects, response bodies, or proxy service.

```sh
set -eu
host=${1:?Provide the verified Week2InternalAlbDns}
case "$host" in internal-*.us-east-1.elb.amazonaws.com) ;; *) exit 2;; esac
case "$host" in *[!a-z0-9.-]*) exit 2;; esac
origin="http://$host:8090"
check() {
  want=$1 path=$2
  shift 2
  got=$(curl --noproxy '*' --max-time 15 --silent --show-error --output /dev/null --write-out '%{http_code}' "$@" "$origin$path")
  printf '%s %s\n' "$got" "$path"
  test "$got" = "$want"
}
check 200 /
check 200 /api/rooms/destinations
check 200 /api/rooms/amenities
check 401 /api/auth/staff
check 401 /api/bookings
check 401 /api/notifications
check 404 /internal
check 404 /actuator/health
check 404 /api/auth/internal
check 404 /api/not-a-service
```

These checks do not prove positive sign-in, metadata forwarding, booking, file upload, SQS acknowledgement, or SMTP. Recheck anonymous public Room GET and confirm that private APIs remain unavailable on public HTTP. See [ECS multiple target groups](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/register-multiple-targetgroups.html) and [SSM remote port-forward prerequisites](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-sessions-start.html).
