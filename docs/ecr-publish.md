# Publish the existing StayViet images to Learner Lab ECR

Use this from a **private local PowerShell terminal** with Docker Desktop running
StayViet. This only publishes the five healthy application images in
`us-east-1`. It does not push MySQL, LocalStack, data volumes, or backups;
create repositories; deploy to ECS; or change GitHub.

1. Open AWS Academy Learner Lab and start a session. Verify the **12-digit AWS
   account ID** in that session's AWS console. Use that account, not an ID from
   a different AWS tab.
2. From the repository root, use one of the commands below. In the local
   masked prompt, enter the three **temporary** values from Lab's AWS CLI
   credential panel. Do not paste them in chat, a repository, or a terminal
   command. The script does not write AWS credentials to a profile.
3. The script verifies STS account, all exact private immutable repositories,
   and that the single shared tag is unused before any Docker push. Add
   `-Push` to make changes; without that switch it only checks. It prints
   and verifies every manifest digest when publication succeeds.

```powershell
.\scripts\publish-stayviet-ecr.ps1 -CheckLocal
.\scripts\publish-stayviet-ecr.ps1 -PromptForLabSession -Push
```

If your private PowerShell already has a live Lab credential environment or a
working profile, skip the prompt. Use the actual console account ID:

```powershell
.\scripts\publish-stayviet-ecr.ps1 -ExpectedAccount <learner-lab-account-id> -Push
# A configured named profile is optional: -Profile <local-profile-name>
```

Use an existing AWS CLI, or install the official AWS SDK into the **ignored**
workspace folder if it is not already present. This does not install globally:

```powershell
py -3.14 -m pip install --index-url https://pypi.org/simple --target scratch/ecr-tools/site-packages "boto3>=1.42,<2"
```

| Local image | ECR repository |
| --- | --- |
| `stayviet-frontend:latest` | `hotel-frontend` |
| `stayviet-user-service:latest` | `hotel-user-service` |
| `stayviet-legacy-room-service:local` | `hotel-room-service` |
| `stayviet-legacy-booking-service:local` | `hotel-booking-service` |
| `stayviet-notification-service:latest` | `hotel-notification-service` |

For a partial upload, inspect the reported immutable tag before retrying. The
script never overwrites a tag or deletes an ECR image. A successful ECR upload is
not an ECS deployment; the current frontend build embeds Docker-only backend
hostnames and needs cloud-specific routing before deployment.
