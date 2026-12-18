"""Publish exactly the running StayViet app images to an approved Learner Lab."""
import argparse
import base64
import csv
import datetime as dt
import getpass
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import subprocess
import sys
import tempfile
import time

REGION = "us-east-1"
PROJECT = "stayviet"
ROOT = Path(__file__).resolve().parent.parent
APP_IMAGES = (
    ("frontend", "stayviet-frontend:latest", "hotel-frontend"),
    ("user-service", "stayviet-user-service:latest", "hotel-user-service"),
    ("room-service", "stayviet-legacy-room-service:local", "hotel-room-service"),
    ("booking-service", "stayviet-legacy-booking-service:local", "hotel-booking-service"),
    ("notification-service", "stayviet-notification-service:latest", "hotel-notification-service")
)
DIGEST = re.compile(r"sha256:[a-f0-9]{64}")
SENSITIVE_ENV = re.compile(r"(?:^|_)(?:PASSWORD|PASSWD|SECRET|TOKEN|CREDENTIALS?|PRIVATE_KEY|ACCESS_KEY)(?:_|$)", re.I)

class Stop(RuntimeError):
    """A safe, operator-facing failure without credentials or response bodies."""

def invoke(cmd, *, env=None, data=None, timeout=30):
    return subprocess.run(cmd, input=data, text=True, env=env, capture_output=True,
                          encoding="utf-8", errors="replace", timeout=timeout)

def checked(cmd, label, *, env=None, data=None, timeout=30):
    r = invoke(cmd, env=env, data=data, timeout=timeout)
    if r.returncode:
        raise Stop(f"{label} failed (exit {r.returncode}); no credential details printed.")
    return r.stdout

def docker_local_context():
    if os.name != "nt":
        raise Stop("This script is scoped to the Windows Docker Desktop checkout.")
    host_setting = os.environ.get("DOCKER_HOST", "")
    if host_setting and not host_setting.startswith("npipe:"):
        raise Stop("DOCKER_HOST points outside local Windows Docker Desktop.")
    context = checked(["docker", "context", "show"], "Docker context").strip()
    endpoint = checked(["docker", "context", "inspect", "--format",
                        '{{(index .Endpoints "docker").Host}}', context], "Docker endpoint").strip()
    if not endpoint.startswith("npipe:"):
        raise Stop("Select the local Windows Docker Desktop context.")
    daemon_env = os.environ.copy()
    for key in ("DOCKER_CONTEXT", "DOCKER_HOST"):
        daemon_env.pop(key, None)
    docker = ["docker", "--host", endpoint]
    engine = checked(docker + ["info", "--format", "{{.OSType}}|{{.OperatingSystem}}"],
                     "Docker engine", env=daemon_env).strip()
    if not engine.startswith("linux|Docker Desktop"):
        raise Stop("Docker Desktop must run Linux containers.")
    return docker, daemon_env

def docker_info(docker, env, kind, reference):
    r = checked(docker + [kind, "inspect", reference],
                f"Docker {kind} inspection for {reference}", env=env)
    data = json.loads(r)
    if len(data) != 1:
        raise Stop("Unexpected Docker inspection result.")
    return data[0]

def check_local(docker, env):
    result = {}
    for app, source, destination in APP_IMAGES:
        img = docker_info(docker, env, "image", source)
        running = docker_info(docker, env, "container", f"{PROJECT}-{app}-1")
        ok = (running["State"]["Running"] and running["State"]["Health"]["Status"] == "healthy"
              and running["Config"]["Labels"].get("com.docker.compose.project") == PROJECT
              and running["Config"]["Labels"].get("com.docker.compose.service") == app)
        if not ok or running["Image"] != img["Id"] or running["Config"]["Image"].split(":")[0] != source.split(":")[0]:
            raise Stop(f"{source} no longer matches the healthy {app} container. Verify the local deployment first.")
        if img["Os"] != "linux" or img["Architecture"] != "amd64" or not DIGEST.fullmatch(img["Id"]):
            raise Stop(f"{source} is not a pinned Linux amd64 image.")
        if img["Config"].get("User") != ("node" if app == "frontend" else "10001:10001"):
            raise Stop(f"{source} does not use the expected non-root application user.")
        # Inspect only image metadata, never the running containers' environment values.
        secrets_in_metadata = [key.split("=", 1)[0] for key in (img["Config"].get("Env") or [])
                               if SENSITIVE_ENV.search(key.split("=", 1)[0])]
        if secrets_in_metadata:
            raise Stop(f"{source} exposes credential-like keys in its image environment; review before publishing.")
        result[source] = (destination, img["Id"])
        print(f"{source} -> {destination} | linux/amd64 | {img['Id']}", flush=True)
    return result

class AwsApi:
    def __init__(self, profile, injected):
        e = os.environ.copy()
        for key in tuple(e):
            if (key == "AWS_ENDPOINT_URL" or key.startswith("AWS_ENDPOINT_URL_")
                    or key.startswith("AWS_CONTAINER_CREDENTIALS_")):
                e.pop(key)
        e.update(AWS_EC2_METADATA_DISABLED="true", AWS_CLI_AUTO_PROMPT="off", AWS_PAGER="",
                 AWS_REGION=REGION, AWS_DEFAULT_REGION=REGION)
        if profile:
            for k in ("AWS_ACCESS_KEY_ID", "AWS_SECRET_ACCESS_KEY", "AWS_SESSION_TOKEN",
                      "AWS_SECURITY_TOKEN", "AWS_PROFILE", "AWS_DEFAULT_PROFILE",
                      "AWS_ROLE_ARN", "AWS_ROLE_SESSION_NAME", "AWS_WEB_IDENTITY_TOKEN_FILE"):
                e.pop(k, None)
        if injected:
            for k in ("AWS_PROFILE", "AWS_DEFAULT_PROFILE", "AWS_SECURITY_TOKEN",
                      "AWS_ROLE_ARN", "AWS_ROLE_SESSION_NAME", "AWS_WEB_IDENTITY_TOKEN_FILE"):
                e.pop(k, None)
            e.update(injected)
        self.env = e
        self.profile = profile
        self.cli = shutil.which("aws.exe") or shutil.which("aws")
        self.urls = {"sts": f"https://sts.{REGION}.amazonaws.com",
                     "ecr": f"https://api.ecr.{REGION}.amazonaws.com"}
        if not self.cli:
            # Keep dependencies in the workspace's ignored tools directory.
            local_sdk = ROOT / "scratch" / "ecr-tools" / "site-packages"
            if local_sdk.is_dir():
                sys.path.insert(0, str(local_sdk))
            try:
                import boto3
                from botocore.config import Config
                from botocore.exceptions import BotoCoreError, ClientError
            except ImportError:
                raise Stop("AWS CLI/SDK missing. Install the official SDK in scratch as described in docs/ecr-publish.md.") from None
            self.client_error = ClientError
            self.sdk_error = BotoCoreError
            old_env = os.environ.copy()
            try:
                os.environ.clear()
                os.environ.update(e)
                s = boto3.Session(profile_name=profile, region_name=REGION)
                creds = s.get_credentials()
                if not creds:
                    raise Stop("No AWS credentials found. Load a live Learner Lab session locally.")
                cfg = Config(connect_timeout=5, read_timeout=12, retries={"mode": "standard", "max_attempts": 3})
                self.clients = {k: s.client(k, endpoint_url=url, config=cfg) for k, url in self.urls.items()}
            except (BotoCoreError, ClientError) as error:
                raise Stop(f"AWS credential provider failed ({type(error).__name__}); refresh the Learner Lab session.") from None
            finally:
                os.environ.clear()
                os.environ.update(old_env)

    def call(self, service, operation, *, cli_args=None, allow_missing=False, raw=False, **kwargs):
        if self.cli:
            action = operation.replace("_", "-")
            cmd = [self.cli, service, action, "--region", REGION, "--endpoint-url", self.urls[service],
                   "--cli-connect-timeout", "5", "--cli-read-timeout", "12"]
            if self.profile:
                cmd += ["--profile", self.profile]
            if not raw:
                cmd += ["--output", "json"]
            res = invoke(cmd + (cli_args or []), env=self.env, timeout=45)
            if res.returncode:
                found = re.search(r"\(([A-Za-z][A-Za-z0-9_]+)\)", res.stderr)
                code = found.group(1) if found else "CredentialsUnavailableOrRequestFailed"
                if allow_missing and code == "ImageNotFoundException":
                    return None
                raise Stop(f"AWS {service}/{action} failed ({code}); refresh session or check Lab permissions.")
            return res.stdout.strip() if raw else json.loads(res.stdout)
        try:
            return getattr(self.clients[service], operation)(**kwargs)
        except self.client_error as error:
            code = str(error.response.get("Error", {}).get("Code", "RequestFailed"))
            if allow_missing and code == "ImageNotFoundException":
                return None
            code = code if re.fullmatch(r"[A-Za-z0-9_]+", code) else "RequestFailed"
            raise Stop(f"AWS {service}/{operation} failed ({code}); refresh session or check Lab permissions.") from None
        except self.sdk_error as error:
            raise Stop(f"AWS {service}/{operation} failed ({type(error).__name__}); no credentials were printed.") from None

    def authorized_registry(self, expected):
        who = self.call("sts", "get_caller_identity")
        if who.get("Account") != expected or not re.fullmatch(
                rf"arn:aws:sts::{expected}:(?:assumed-role|federated-user)/.+", who.get("Arn", "")):
            raise Stop("STS is not a temporary session in the expected Learner Lab account.")
        return f"{expected}.dkr.ecr.{REGION}.amazonaws.com"

    def check_repositories(self, account, registry, repo_names):
        flag = ["--registry-id", account, "--repository-names"] + list(repo_names)
        result = self.call("ecr", "describe_repositories", cli_args=flag,
                           registryId=account, repositoryNames=list(repo_names))
        repos = {r["repositoryName"]: r for r in result.get("repositories", [])}
        if set(repos) != set(repo_names):
            raise Stop("Not all five existing ECR repositories could be verified.")
        for name, row in repos.items():
            if (row.get("repositoryUri") != f"{registry}/{name}"
                    or row.get("registryId") != account or row.get("imageTagMutability") != "IMMUTABLE"):
                raise Stop(f"ECR repository {name} does not match the expected private immutable Lab repository.")

    def current_digest(self, account, repo, tag):
        flag = ["--registry-id", account, "--repository-name", repo, "--image-ids", f"imageTag={tag}"]
        val = self.call("ecr", "describe_images", cli_args=flag, allow_missing=True, registryId=account,
                        repositoryName=repo, imageIds=[{"imageTag": tag}])
        if not val:
            return None
        rows = val.get("imageDetails", [])
        if not rows:
            return None
        if len(rows) != 1 or tag not in rows[0].get("imageTags", []) or not DIGEST.fullmatch(rows[0].get("imageDigest", "")):
            raise Stop(f"Unexpected manifest metadata for {repo}:{tag}.")
        return rows[0]["imageDigest"]

    def docker_auth(self, registry):
        if self.cli:
            pw = self.call("ecr", "get_login_password", raw=True)
            return base64.b64encode(f"AWS:{pw}".encode()).decode()
        r = self.call("ecr", "get_authorization_token")
        expected = [a.get("authorizationToken", "") for a in r.get("authorizationData", [])
                    if a.get("proxyEndpoint") == "https://" + registry]
        if len(expected) != 1 or not expected[0] or not base64.b64decode(expected[0]).startswith(b"AWS:"):
            raise Stop("ECR did not return an authorization token for the verified private registry.")
        return expected[0]

def prompt(args):
    supplied = None
    account = args.expected_account or os.environ.get("STAYVIET_ECR_ACCOUNT", "")
    if args.prompt_lab_session:
        if not sys.stdin.isatty() or not sys.stderr.isatty():
            raise Stop("Run the masked credential prompt from a private interactive PowerShell terminal.")
        if not account:
            account = input("Expected Learner Lab AWS account ID (12 digits): ").strip()
        if not re.fullmatch(r"(?!0{12}$)[0-9]{12}", account):
            raise Stop("Expected the exact 12 digit Learner Lab AWS account ID.")
        supplied = {
            "AWS_ACCESS_KEY_ID": getpass.getpass("Temporary AWS access key ID (hidden): ").strip(),
            "AWS_SECRET_ACCESS_KEY": getpass.getpass("Temporary AWS secret access key (hidden): ").strip(),
            "AWS_SESSION_TOKEN": getpass.getpass("Temporary AWS session token (hidden): ").strip()
        }
        if not supplied["AWS_ACCESS_KEY_ID"].startswith("ASIA") or not all(supplied.values()):
            raise Stop("Use all three temporary AWS Academy Learner Lab credentials, not a long-lived access key.")
    if not re.fullmatch(r"(?!0{12}$)[0-9]{12}", account):
        raise Stop("Provide -ExpectedAccount from the Learner Lab console (or STAYVIET_ECR_ACCOUNT locally).")
    return account, supplied

def publish(docker, docker_env, api, account, registry, images, tag):
    verified = []
    stage = None
    # A separate temporary auth file avoids Docker login writing to the user's helper.
    local_temp = (Path.home() / "AppData" / "Local" / "Temp").resolve()
    if not local_temp.is_dir() or not local_temp.is_relative_to(Path.home().resolve()):
        raise Stop("A private Windows user profile temporary directory is required for Docker authentication.")
    with tempfile.TemporaryDirectory(prefix="stayviet-ecr-docker-", dir=local_temp) as tmp:
        rows = list(csv.reader(checked(["whoami", "/user", "/fo", "csv", "/nh"], "Windows identity").splitlines()))
        sid = rows[-1][-1] if rows else ""
        if not re.fullmatch(r"S-1-(?:[0-9]+-)*[0-9]+", sid):
            raise Stop("Could not verify the owner of the private temporary Docker auth directory.")
        checked(["icacls", tmp, "/inheritance:r", "/grant:r", f"*{sid}:(OI)(CI)F", "*S-1-5-18:(OI)(CI)F"],
                "Temporary Docker auth directory permissions")
        cfg = Path(tmp) / "config.json"
        cfg.write_text(json.dumps({"auths": {registry: {"auth": api.docker_auth(registry)}}}), encoding="utf-8")
        isolated = [docker[0], "--config", tmp] + docker[1:]
        try:
            for source, (repo, image_id) in images.items():
                destination = f"{registry}/{repo}:{tag}"
                stage = destination
                if docker_info(docker, docker_env, "image", source)["Id"] != image_id:
                    raise Stop(f"{source} changed after preflight. No further images will be published.")
                if api.current_digest(account, repo, tag):
                    raise Stop(f"The previously unused immutable tag now exists in {repo}. No overwrite attempted.")
                checked(isolated + ["image", "tag", image_id, destination], "Local Docker tag", env=docker_env)
                print(f"Pushing {destination}", flush=True)
                res = invoke(isolated + ["image", "push", destination], env=docker_env, timeout=1800)
                if res.returncode:
                    raise Stop(f"Docker could not push {repo}:{tag}; inspect ECR for a partial upload before retrying.")
                detail = re.search(r"(?m)^.*digest:\s*(sha256:[a-f0-9]{64})\s+size:\s*[0-9]+\s*$",
                                   res.stdout + "\n" + res.stderr)
                if not detail:
                    raise Stop(f"Docker did not report a manifest digest for {repo}:{tag}. Inspect ECR before retrying.")
                digest = detail.group(1)
                for _ in range(6):
                    if api.current_digest(account, repo, tag) == digest:
                        break
                    time.sleep(2)
                else:
                    raise Stop(f"ECR did not confirm the same digest for {repo}:{tag}. Inspect ECR before retrying.")
                verified.append((destination, digest))
                print(f"Verified {destination} {digest}", flush=True)
        except (Stop, subprocess.TimeoutExpired, KeyboardInterrupt) as exc:
            print(f"Publication stopped at {stage or 'registry authentication'}; {len(verified)} of 5 digests verified.",
                  file=sys.stderr, flush=True)
            print("No ECR repositories or tags were deleted. Check the attempted tag before any retry.",
                  file=sys.stderr, flush=True)
            if isinstance(exc, Stop):
                raise
            raise Stop("Publication interrupted; remote completion may be partial.") from None

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--check-local", action="store_true", help="Read-only Docker check; no AWS calls.")
    p.add_argument("--expected-account", help="Exact Learner Lab account ID from its console.")
    p.add_argument("--profile", help="Named local AWS CLI/SDK profile already authenticated.")
    p.add_argument("--prompt-lab-session", action="store_true", help="Masked temporary credentials in local terminal.")
    p.add_argument("--tag", help="Shared immutable tag; default generates a unique UTC tag.")
    p.add_argument("--push", action="store_true", help="Actually publish. Without this flag all checks are read-only.")
    a = p.parse_args()
    if a.check_local and (a.push or a.prompt_lab_session):
        p.error("--check-local does not support --push or --prompt-lab-session")
    if a.prompt_lab_session and a.profile:
        p.error("Choose an existing profile or a temporary masked session, not both.")
    docker, denv = docker_local_context()
    images = check_local(docker, denv)
    print("Five healthy Linux amd64 app images match; image metadata does not contain credential-like environment keys.")
    if a.check_local:
        return
    acct, supplied = prompt(a)
    api = AwsApi(a.profile, supplied)
    registry = api.authorized_registry(acct)
    repos = tuple(v[0] for v in images.values())
    api.check_repositories(acct, registry, repos)
    stamp = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dt%H%M%Sz")
    tag = a.tag or f"stayviet-{stamp}-{secrets.token_hex(4)}"
    if not re.fullmatch(r"stayviet-[a-z0-9][a-z0-9_.-]{7,85}", tag):
        raise Stop("Use a unique stayviet-* tag (not latest).")
    for repo in repos:
        if api.current_digest(acct, repo, tag):
            raise Stop(f"Tag {tag} already exists in {repo}; no repository will be overwritten.")
    print(f"Verified temporary session and five immutable private repositories in account {acct}, {REGION}. Shared tag: {tag}")
    if a.push:
        publish(docker, denv, api, acct, registry, images, tag)
        print(f"Published and verified all five manifests for {tag}. No ECS deployment started.")
    else:
        print("Read-only ECR check completed. No image, tag, or repository changes made.")

if __name__ == "__main__":
    try:
        main()
    except Stop as e:
        print(f"Stopped: {e}", file=sys.stderr)
        sys.exit(2)
    except (FileNotFoundError, subprocess.TimeoutExpired, json.JSONDecodeError) as e:
        print(f"Stopped: local tool or response check failed ({type(e).__name__}). No credentials printed.",
              file=sys.stderr)
        sys.exit(2)
