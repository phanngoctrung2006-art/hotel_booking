# StayViet with the existing local demo database

This optional local profile points the frontend at `http://localhost:13000` to
the **same original Docker MySQL** used by the old `:3000` demo. It does not
copy its data into the new database. The original MySQL container is
`project_cuoiki-demo-mysql-1`; its data is in `project_cuoiki_demo-mysql-data`.
Do not start the old host application at the same time. Keep both original
volumes; do not use `docker compose down -v`.

From the StayViet repository root, start the original MySQL and ensure its
name alias exists on the `stayviet_default` Docker network:

```powershell
docker start project_cuoiki-demo-mysql-1
# Only if the original container is not already attached with this alias:
docker network connect --alias legacy-demo-mysql stayviet_default project_cuoiki-demo-mysql-1
```

Use both private env files. The second includes the original MySQL authentication,
new independent local signing keys, and separate notification resources; it is
not a sample that belongs in Git. Credentials are passed at runtime, not into
image builds.

```powershell
$base = @('--env-file', 'scratch/stayviet-compose.env', '-f', 'compose.stayviet.yaml')
$legacy = @('--env-file', 'scratch/stayviet-compose.env', '--env-file', 'scratch/stayviet-private/legacy.env', '-f', 'compose.stayviet.yaml', '-f', 'compose.stayviet.legacy-db.yaml')
docker compose @legacy build booking-service room-service
docker compose @base stop frontend
docker compose @legacy up -d --no-build --no-deps --force-recreate --wait user-service room-service booking-service notification-service
docker compose @legacy up -d --no-build --no-deps --wait frontend
```

Sign in again at <http://localhost:13000> with an account from the **old** demo.
Tokens from either pre-switch stack are rejected. The MySQL-backed services use
the existing schema without automatically running Flyway, DDL, SQL seeds, or
synthetic accounts. Booking recovery, automatic expiry/release reconciliation,
document-retention cleanup and booking outbox publishing are paused in this
profile. Manual operations can still update the old database; any new booking
notification outbox entries wait for the worker to be intentionally re-enabled.
The emulator's notification namespace is separate; existing notifications from
either stack are not migrated or deleted. SMTP remains disabled (registration
and password recovery by email will be unavailable until SMTP is configured).

## Roll back to the new isolated MySQL

The base profile still uses `stayviet_mysql-data` and its own signing keys.
Stop frontend traffic, restore the base profile to the four backend services,
then reopen the frontend. No data is moved between volumes:

```powershell
$base = @('--env-file', 'scratch/stayviet-compose.env', '-f', 'compose.stayviet.yaml')
docker compose @base stop frontend
docker compose @base up -d --no-build --no-deps --force-recreate --wait user-service room-service booking-service notification-service
docker compose @base up -d --no-build --no-deps --wait frontend
# Only when no app is using this original local database:
docker stop project_cuoiki-demo-mysql-1
```


## Backup for this cutover

The pre-switch data directory was archived with the original MySQL stopped. The
protected Docker volume `stayviet-legacy-backup-20261216-125317` holds
`mysql-data.tar.gz` and its SHA-256 manifest. Archive verification passed. This
backup contains private demo records: do not publish the volume, extract it into
the repository, or delete it with a prune command. The rollback above normally
only changes which database the app uses; it does not restore or overwrite
either database.

