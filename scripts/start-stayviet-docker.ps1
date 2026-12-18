[CmdletBinding()]
param([switch]$Build)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$volume = 'project_cuoiki_demo-mysql-data'
$original = 'project_cuoiki-demo-mysql-1'
$managed = 'stayviet-mysql-1'
$apps = @('user-service', 'room-service', 'booking-service', 'notification-service', 'frontend')
$composeArgs = @(
    'compose',
    '--project-name', 'stayviet',
    '--env-file', 'scratch/stayviet-compose.env',
    '--env-file', 'scratch/stayviet-private/legacy.env',
    '-f', 'compose.stayviet.legacy.yaml'
)

function Invoke-CheckedDocker([string[]]$Arguments) {
    & docker @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Docker failed (exit $LASTEXITCODE). No automatic cleanup or volume deletion was attempted."
    }
}

function Assert-OriginalVolumeAvailable {
    $resolvedVolume = Invoke-CheckedDocker @('volume', 'inspect', '--format', '{{.Name}}', $volume)
    if ($resolvedVolume -ne $volume) { throw 'The original demo MySQL volume is unavailable.' }

    $sourceFormat = '{{.State.Running}}|{{.State.Restarting}}|{{.HostConfig.RestartPolicy.Name}}|{{range .Mounts}}{{if eq .Destination "/var/lib/mysql"}}{{.Name}}{{end}}{{end}}'
    $sourceState = Invoke-CheckedDocker @('container', 'inspect', '--format', $sourceFormat, $original)
    if ($sourceState -ne "false|false|no|$volume") {
        throw 'The original MySQL container must be stopped, keep its original volume and not auto-restart.'
    }

    $names = @(Invoke-CheckedDocker @('ps', '-a', '--format', '{{.Names}}'))
    if ($names -contains $managed) {
        $targetFormat = '{{index .Config.Labels "com.docker.compose.project"}}|{{index .Config.Labels "com.docker.compose.service"}}|{{index .Config.Labels "io.stayviet.database"}}|{{range .Mounts}}{{if eq .Destination "/var/lib/mysql"}}{{.Name}}{{end}}{{end}}'
        $targetState = Invoke-CheckedDocker @('container', 'inspect', '--format', $targetFormat, $managed)
        if ($targetState -ne "stayviet|mysql|original-demo|$volume") {
            throw 'A different stayviet-mysql-1 container exists. This launcher will not replace it.'
        }
    }

    $currentUsers = @(Invoke-CheckedDocker @('ps', '--filter', "volume=$volume", '--format', '{{.Names}}'))
    if (@($currentUsers | Where-Object { $_ -ne $managed }).Count -ne 0) {
        throw 'Another running container has the original MySQL volume attached. Do not run two MySQL processes on one datadir.'
    }
}

Push-Location -LiteralPath $root
try {
    foreach ($path in @('compose.stayviet.legacy.yaml', 'scratch/stayviet-compose.env', 'scratch/stayviet-private/legacy.env')) {
        if (-not (Test-Path -LiteralPath $path -PathType Leaf)) { throw "Missing local file: $path" }
    }
    if ($env:DOCKER_HOST -and $env:DOCKER_HOST -notmatch '^npipe:') {
        throw 'Use local Windows Docker Desktop, not a remote Docker endpoint.'
    }
    $context = Invoke-CheckedDocker @('context', 'show')
    $endpoint = Invoke-CheckedDocker @('context', 'inspect', '--format', '{{(index .Endpoints "docker").Host}}', $context)
    $platform = Invoke-CheckedDocker @('info', '--format', '{{.OSType}}|{{.OperatingSystem}}')
    if ($endpoint -notmatch '^npipe:' -or $platform -notmatch '^linux\|Docker Desktop') {
        throw 'This launcher is intended for local Docker Desktop in Linux-container mode.'
    }
    Assert-OriginalVolumeAvailable
    Invoke-CheckedDocker ($composeArgs + @('config', '--quiet'))
    if ($Build) {
        Invoke-CheckedDocker ($composeArgs + @('build') + $apps)
        Assert-OriginalVolumeAvailable
    }
    Invoke-CheckedDocker ($composeArgs + @('up', '-d', '--no-build', '--pull', 'never', '--wait', '--wait-timeout', '420'))
    Invoke-CheckedDocker ($composeArgs + @('ps'))
    Write-Host 'StayViet: http://localhost:13000 | MySQL Workbench: 127.0.0.1:33306'
}
finally {
    Pop-Location
}
