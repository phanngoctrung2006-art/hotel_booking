param(
    [switch]$Build, [switch]$Demo, [switch]$ExistingDemo,
    [string]$FrontendDirectory = 'frontend', [string]$UserJar,
    [ValidateRange(1, 600)][int]$StartupTimeoutSeconds = 70
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$config = Join-Path $root '.env'
if (-not (Test-Path -LiteralPath $config)) { throw 'Tạo .env tại gốc dự án rồi điền cấu hình local theo README.md.' }
$lines = @(Get-Content -LiteralPath $config)
foreach ($line in $lines) {
    if ($line -match '^([A-Z][A-Z0-9_]*)=(.*)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
if ($ExistingDemo) {
    if ($Demo -or $Build) { throw 'Chạy -ExistingDemo riêng để dùng dữ liệu và JAR đã có.' }
    $legacy = Join-Path $root 'scratch/stayviet-private/legacy.env'
    $settings = @{}
    foreach ($line in Get-Content -LiteralPath $legacy) {
        if ($line -match '^STAYVIET_LEGACY_([A-Z_]+)=(.+)$') {
            $settings[$Matches[1]] = $Matches[2].Trim([char]39, [char]34)
        }
    }
    foreach ($key in 'MYSQL_USER','MYSQL_PASSWORD','JWT_SECRET','INTERNAL_SECRET','QUEUE_NAME','NOTIFICATION_TABLE') {
        if (-not $settings[$key]) { throw "Thiếu STAYVIET_LEGACY_$key trong cấu hình local." }
    }
    $env:MYSQL_HOST = '127.0.0.1'
    $env:MYSQL_PORT = $env:HOTEL_DEMO_MYSQL_PORT
    $env:MYSQL_USER = $settings.MYSQL_USER
    $env:MYSQL_PASSWORD = $settings.MYSQL_PASSWORD
    $env:HOTEL_JWT_SECRET = $settings.JWT_SECRET
    $env:HOTEL_INTERNAL_SECRET = $settings.INTERNAL_SECRET
    $env:HOTEL_QUEUE_NAME = $settings.QUEUE_NAME
    $env:HOTEL_NOTIFICATION_TABLE = $settings.NOTIFICATION_TABLE
    $env:AWS_ENDPOINT_URL = 'http://127.0.0.1:4566'
    $env:SPRING_FLYWAY_ENABLED = 'false'
    $env:SPRING_SQL_INIT_MODE = 'never'
    $env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'none'
    $env:STAYVIET_MAINTENANCE_ENABLED = 'false'
    if (-not $env:SMTP_USER -or -not $env:SMTP_PASSWORD -or -not $env:SMTP_FROM) {
        throw 'Thiếu thông tin SMTP trong .env.'
    }
}
if ($Demo) {
    $defaults = [ordered]@{
        HOTEL_DEMO_MYSQL_PORT = '33306'
        HOTEL_DEMO_DB_PASSWORD = $null
        HOTEL_DEMO_JWT_SECRET = $null
        HOTEL_DEMO_INTERNAL_SECRET = $null
        HOTEL_DEMO_ADMIN_PASSWORD = $null
        HOTEL_DEMO_CUSTOMER_PASSWORD = $null
    }
    $changed = $false
    foreach ($entry in $defaults.GetEnumerator()) {
        $key = $entry.Key
        if ([Environment]::GetEnvironmentVariable($key, 'Process')) { continue }
        $value = $entry.Value
        if ($null -eq $value) {
            $value = [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(32)).ToLowerInvariant()
        }
        if ($lines -contains "$key=") { $lines = $lines -replace ('^{0}=$' -f $key), "$key=$value" }
        else { $lines += "$key=$value" }
        [Environment]::SetEnvironmentVariable($key, $value, 'Process')
        $changed = $true
    }
    if ($changed) { Set-Content -LiteralPath $config -Value $lines -Encoding utf8NoBOM }

    $env:MYSQL_HOST = '127.0.0.1'
    $env:MYSQL_PORT = $env:HOTEL_DEMO_MYSQL_PORT
    $env:MYSQL_USER = 'stayviet_demo'
    $env:MYSQL_PASSWORD = $env:HOTEL_DEMO_DB_PASSWORD
    $env:HOTEL_JWT_SECRET = $env:HOTEL_DEMO_JWT_SECRET
    $env:HOTEL_INTERNAL_SECRET = $env:HOTEL_DEMO_INTERNAL_SECRET
    $env:HOTEL_LOCAL_ADMIN_EMAIL = 'admin@stayviet.test'
    $env:HOTEL_LOCAL_ADMIN_PASSWORD = $env:HOTEL_DEMO_ADMIN_PASSWORD
    $env:HOTEL_LOCAL_CUSTOMER_EMAIL = 'guest@stayviet.test'
    $env:HOTEL_LOCAL_CUSTOMER_PASSWORD = $env:HOTEL_DEMO_CUSTOMER_PASSWORD
    $env:AWS_ENDPOINT_URL = 'http://127.0.0.1:4566'
    $env:HOTEL_QUEUE_NAME = 'hotel-demo-events'
    $env:HOTEL_NOTIFICATION_TABLE = 'hotel-demo-notifications'
}
if (-not $env:MYSQL_USER -or -not $env:HOTEL_JWT_SECRET -or -not $env:HOTEL_INTERNAL_SECRET) {
    throw 'Cần MYSQL_USER, HOTEL_JWT_SECRET và HOTEL_INTERNAL_SECRET trong .env.'
}
$portKeys = [ordered]@{
    'frontend' = 'FRONTEND_PORT'
    'user-service' = 'USER_SERVICE_PORT'
    'room-service' = 'ROOM_SERVICE_PORT'
    'booking-service' = 'BOOKING_SERVICE_PORT'
    'notification-service' = 'NOTIFICATION_SERVICE_PORT'
}
$ports = @{}
foreach ($entry in $portKeys.GetEnumerator()) {
    $port = 0
    $value = [Environment]::GetEnvironmentVariable($entry.Value, 'Process')
    if (-not [int]::TryParse($value, [ref]$port) -or $port -lt 1 -or $port -gt 65535) {
        throw "Điền cổng hợp lệ (1–65535) cho $($entry.Value) trong .env."
    }
    if ($ports.ContainsValue($port)) { throw "Cổng $port bị trùng trong .env." }
    $ports[$entry.Key] = $port
}
$serviceNames = $portKeys.Keys | Where-Object { $_ -ne 'frontend' }
$javaSettings = java.exe -XshowSettings:properties -version 2>&1 | ForEach-Object { $_.ToString() }
$homeLine = $javaSettings | Where-Object { $_ -match '^\s*java.home\s*=' } | Select-Object -First 1
if (-not $homeLine) { throw 'Không xác định được Java runtime. Kiểm tra java.exe trong PATH.' }
$java = Join-Path (($homeLine -split '=', 2)[1].Trim()) 'bin/java.exe'

Push-Location $root
$services = @()
try {
    if ($Build) {
        mvn.cmd -f backend/pom.xml package
        if ($LASTEXITCODE -ne 0) { throw 'Backend build failed' }
        npm.cmd --prefix frontend ci
        if ($LASTEXITCODE -ne 0) { throw 'Frontend dependency install failed' }
        npm.cmd --prefix frontend run build
        if ($LASTEXITCODE -ne 0) { throw 'Frontend build failed' }
    }
    if ($ExistingDemo) {
        if (-not (Test-Path -LiteralPath "$FrontendDirectory/package.json")) { throw 'Thiếu frontend.' }
        if ($UserJar -and -not (Test-Path -LiteralPath $UserJar)) { throw 'Thiếu JAR User Service.' }
        foreach ($name in $serviceNames) {
            if (-not (Test-Path -LiteralPath "scratch/runtime/ecr-jars/$name.jar")) {
                throw "Thiếu JAR đã xác minh của $name trong scratch/runtime/ecr-jars."
            }
        }
        $volume = 'project_cuoiki_demo-mysql-data'
        $attached = docker ps --filter "volume=$volume" --format '{{.Names}}'
        if ($LASTEXITCODE -ne 0 -or ($attached | Where-Object { $_ -ne 'project_cuoiki-demo-mysql-1' })) {
            throw 'MySQL đang được dùng ở nhóm Docker khác hoặc Docker Desktop chưa sẵn sàng.'
        }
        $mounted = docker inspect --format '{{range .Mounts}}{{if eq .Destination "/var/lib/mysql"}}{{.Name}}{{end}}{{end}}' project_cuoiki-demo-mysql-1
        if ($LASTEXITCODE -ne 0 -or $mounted -ne $volume) { throw 'Không tìm thấy volume MySQL demo cũ.' }
        docker compose -p project_cuoiki -f compose.local.yaml --profile demo start --wait --wait-timeout 150 demo-mysql aws-local
        if ($LASTEXITCODE -ne 0) { throw 'Không khởi động được MySQL hoặc LocalStack hiện có.' }
    }
    if ($Demo) {
        docker compose -f compose.local.yaml --profile demo up -d --wait --wait-timeout 150
        if ($LASTEXITCODE -ne 0) { throw 'Không khởi động được MySQL demo hoặc AWS local. Kiểm tra Docker Desktop.' }
    }
    $logs = Join-Path $root 'scratch/runtime'
    New-Item -ItemType Directory -Path $logs -Force | Out-Null
    foreach ($name in $serviceNames) {
        $jar = Join-Path $root "backend/$name/target/$name-0.1.0.jar"
        if ($ExistingDemo) { $jar = Join-Path $logs "ecr-jars/$name.jar" }
        if ($ExistingDemo -and $name -eq 'user-service' -and $UserJar) { $jar = (Resolve-Path -LiteralPath $UserJar).Path }
        if (-not (Test-Path -LiteralPath $jar)) { throw "Thiếu bản build $name. Chạy lại với -Build." }
        $services += Start-Process -FilePath $java -ArgumentList @('-jar',('"'+$jar+'"'),'--server.address=127.0.0.1') -PassThru -WindowStyle Hidden -RedirectStandardOutput (Join-Path $logs "$name.log") -RedirectStandardError (Join-Path $logs "$name-error.log")
    }
    $until = (Get-Date).AddSeconds($StartupTimeoutSeconds)
    foreach ($name in $serviceNames) {
        while ($true) {
            $process = $services[$serviceNames.IndexOf($name)]
            if ($process.HasExited) { throw "$name đã dừng. Kiểm tra scratch/runtime/$name.log." }
            try {
                $response = Invoke-RestMethod "http://127.0.0.1:$($ports[$name])/actuator/health" -TimeoutSec 2
                if ($response.status -eq 'UP') { break }
            } catch {}
            if ((Get-Date) -ge $until) { throw "Chưa khởi động được $name. Kiểm tra scratch/runtime/$name.log." }
            Start-Sleep -Milliseconds 600
        }
    }
    if ($Demo) {
        Get-Content -LiteralPath (Join-Path $root 'scripts/local-room-demo.sql') -Raw -Encoding utf8 |
            docker compose -f compose.local.yaml --profile demo exec -T demo-mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --default-character-set=utf8mb4 -u "$MYSQL_USER"'
        if ($LASTEXITCODE -ne 0) { throw 'Không nạp được danh mục khách sạn demo.' }
        Write-Host 'Tài khoản: guest@stayviet.test và admin@stayviet.test. Mật khẩu nằm ở HOTEL_DEMO_*_PASSWORD trong .env.'
    }
    $frontendMode = if ($ExistingDemo) { 'dev' } else { 'start' }
    npm.cmd --prefix $FrontendDirectory run $frontendMode -- --hostname 127.0.0.1 --port $ports['frontend']
} finally {
    foreach ($service in $services) {
        if (-not $service.HasExited) { Stop-Process -Id $service.Id }
    }
    Pop-Location
}
