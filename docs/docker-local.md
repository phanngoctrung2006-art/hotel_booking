# StayViet: local Docker Compose

Run from the root of your **local** StayViet checkout with Docker Desktop running
Linux containers. This stack is separate from `compose.local.yaml`; it does not
stop that stack or reuse its database. It runs the four Spring Boot services,
Next.js, MySQL and a local DynamoDB/SNS/SQS emulator. Only the frontend is
published, bound to `127.0.0.1:13000` by default.

The Docker builds use Java 17, Maven, Node.js 24 and the committed npm lockfile.
Restore the local Flyway migrations and the following local files if your clean
Git checkout does not contain SQL (as requested): `scripts/demo-mysql-init.sql`
and, for the optional demo seed, `scripts/local-room-demo.sql`. The source-only
GitHub branches deliberately do not carry these files. A source-only clone may
compile, but the MySQL-backed services need their schema to start. Copy the
original local files rather than generating placeholder migrations.

Set these variables in your terminal for the lifetime of the demo. Use a private
env file instead if you want to reuse the stack later (do not commit it).
For disposable local testing you can generate random values in PowerShell:

```powershell
$env:STAYVIET_DB_ROOT_PASSWORD = [guid]::NewGuid().ToString('N')
$env:STAYVIET_DB_PASSWORD = [guid]::NewGuid().ToString('N')
$env:STAYVIET_JWT_SECRET = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
$env:STAYVIET_INTERNAL_SECRET = [guid]::NewGuid().ToString('N')
docker compose -f compose.stayviet.yaml --parallel 1 build
docker compose -f compose.stayviet.yaml up -d --wait --wait-timeout 420
docker compose -f compose.stayviet.yaml ps
```

Use the same database password when restarting a stack backed by an existing
named volume. To load the optional synthetic hotel/room seed after Flyway:

```powershell
docker compose -f compose.stayviet.yaml --profile demo-data run --rm seed-rooms
```

Open <http://127.0.0.1:13000>. Set `STAYVIET_FRONTEND_PORT` before `up` to
use another free loopback port. Watch service health with `docker compose -f
compose.stayviet.yaml ps`, and stop these containers (without deleting volumes):

```powershell
docker compose -f compose.stayviet.yaml down
```

All SMTP settings are injected **only at runtime**: `STAYVIET_SMTP_HOST`,
`STAYVIET_SMTP_PORT`, `STAYVIET_SMTP_AUTH`, `STAYVIET_SMTP_TLS`,
`STAYVIET_SMTP_USER`, `STAYVIET_SMTP_PASSWORD`, and `STAYVIET_SMTP_FROM`. The default
host is intentionally unusable; the stack starts without sending real mail, but
registration and password reset require a reachable SMTP server. For a local
demo, use a non-relaying test receiver. This stack does not run a mail catcher
or use credentials from the existing application. If wanted, set
`STAYVIET_ADMIN_EMAIL` and `STAYVIET_ADMIN_PASSWORD`, and/or
`STAYVIET_CUSTOMER_EMAIL` and `STAYVIET_CUSTOMER_PASSWORD` to create optional
local demo accounts when the User Service first starts.

Optional Google Sign-In: set `STAYVIET_GOOGLE_CLIENT_ID` to the **public** Google
OAuth client ID before building. This value is supplied to the Next.js build and
to User Service at runtime. Configure your local frontend origin in your Google
client configuration. A client secret is not needed or accepted by this stack.


## Local verification

On Windows Docker Desktop, all seven services reported healthy and the frontend
served the demo. A seeded smoke test exercised real MySQL availability and
booking flows, web notifications through local SNS/SQS/DynamoDB, and OTP and
booking emails using a temporary, non-relaying test fixture. No external email
was sent. An Edge smoke test also checked Vietnamese text, 12 local destination
photos, and search filters through the hotel page and Back.

LocalStack can take tens of seconds to initialize DynamoDB on its first use.
If the first notification request times out after a cold start, warm the local
DynamoDB before retrying (include your usual `--env-file` if applicable):

```powershell
docker compose -f compose.stayviet.yaml exec -T aws-local awslocal dynamodb list-tables
```

