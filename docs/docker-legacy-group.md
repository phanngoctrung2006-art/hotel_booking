# StayViet Docker group with the original demo database

The single Docker Desktop project **stayviet** runs seven containers: frontend,
User, Room, Booking, Notification, LocalStack, and MySQL. Use this local
configuration by itself, not combined with the base/legacy overlay files.

- Web: <http://localhost:13000>.
- MySQL Workbench: host `127.0.0.1`, port `33306`, existing demo user
  `stayviet_demo`, and its existing password. The schemas are `booking_db`,
  `room_db`, and `user_db`.
- MySQL mounts the actual existing external volume `project_cuoiki_demo-mysql-data`.
  No rows are copied, no migration or seed is run, and the entrypoint rejects an
  empty or incomplete datadir. Both the previously stopped MySQL and the managed
  MySQL use the same loopback port; only one may run at a time.
- The new scratch volume `stayviet_mysql-data` and the protected backup
  `stayviet-legacy-backup-20261216-125317` are not mounted by the group.

In PowerShell at the repository root:

```powershell
.\scripts\start-stayviet-docker.ps1 -Build  # Build five app images and start
.\scripts\start-stayviet-docker.ps1         # Reuse the already built images
```

The launcher requires Docker Desktop in Linux-container mode, the old container
`project_cuoiki-demo-mysql-1` stopped, and the two existing private local env
files. It does not echo credentials or regenerate keys. LocalStack is not
published to the host. Existing OAuth configuration is carried forward without
editing Google Cloud. SMTP, automatic booking/room maintenance and outbox
publishing stay disabled so starting the demo cannot expire historical stays,
delete guest documents, replay old events, or send real email. The prior account
verification and role restrictions remain in force. No legacy data is sent to
an external service.

To **stop** the group without removing anything:

```powershell
$composeArgs = @('--project-name', 'stayviet', '--env-file', 'scratch/stayviet-compose.env', '--env-file', 'scratch/stayviet-private/legacy.env', '-f', 'compose.stayviet.legacy.yaml')
docker compose @composeArgs stop
```

To return the original volume to the retired MySQL container, first stop the
group as above, confirm `stayviet-mysql-1` is stopped, then use
`docker start project_cuoiki-demo-mysql-1`. The original container is preserved
for rollback; never start it while the new managed MySQL is running. Do not
use volume pruning, delete a data container, or import/restore a file for a
normal switch.
