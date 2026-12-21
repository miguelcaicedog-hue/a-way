param(
    [switch]$ForceBuild,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$repoRoot = Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..')
Set-Location $repoRoot

if (-not (Test-Path 'docker-compose.yml')) {
    throw 'No está docker-compose.yml. Ejecuta la skill desde la raíz del repositorio a-way.'
}

. (Join-Path $PSScriptRoot '..\..\lib\Bump-BuildNumber.ps1')
. (Join-Path $PSScriptRoot '..\..\lib\Start-CloudflaredTunnel.ps1')
. (Join-Path $PSScriptRoot '..\..\lib\Start-AwayCloudflaredGuard.ps1')
. (Join-Path $PSScriptRoot '..\..\lib\Start-AwayFfmpeg.ps1')
. (Join-Path $PSScriptRoot '..\..\lib\Wait-AwayApiHealth.ps1')
. (Join-Path $PSScriptRoot '..\..\lib\Test-AwayInternet.ps1')

$internet = Test-AwayInternet
if ($internet) {
    Write-Output 'internet=si'
    $env:OFFLINE_BUILD = '0'
} else {
    Write-Output 'internet=no'
    Write-Output 'Sin internet: se compila con imágenes y cachés locales. El túnel de TikTok quedará sin funcionar.'
    $env:OFFLINE_BUILD = '1'
}

$llave = [System.Environment]::GetEnvironmentVariable('APP_CIFRADO_LLAVE', 'Process')
if (-not $llave) {
    $llave = [System.Environment]::GetEnvironmentVariable('APP_CIFRADO_LLAVE', 'User')
}
if (-not $llave) {
    $llave = [System.Environment]::GetEnvironmentVariable('APP_CIFRADO_LLAVE', 'Machine')
}
if (-not $llave) {
    throw 'Falta APP_CIFRADO_LLAVE en el entorno. Defínela en el usuario de Windows o en esta ventana antes de levantar la API.'
}
$env:APP_CIFRADO_LLAVE = $llave

docker compose version | Out-Null
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Compose no respondió. Comprueba que Docker Desktop esté en ejecución.'
}

Get-CimInstance Win32_Process -Filter "Name = 'node.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'vite' } |
    ForEach-Object {
        Write-Output "Deteniendo Vite pid=$($_.ProcessId)"
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
    }

Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'a-way-core|spring-boot:run|AwayCoreApplication' } |
    ForEach-Object {
        Write-Output "Deteniendo API local pid=$($_.ProcessId)"
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
    }

$servicios = docker compose ps --status running --services
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Compose no listó servicios. Comprueba que Docker Desktop esté en ejecución.'
}
if ($servicios -notcontains 'postgres') {
    throw 'postgres no está en marcha. Esta skill no lo levanta ni lo detiene; arráncalo aparte y vuelve a intentar.'
}

$coreStale = Test-AwayComposeImageStale -RepoRoot $repoRoot -Service 'a-way-core' -WatchPaths @(
    'a-way-core\pom.xml', 'a-way-core\Dockerfile', 'a-way-core\src'
)
$webStale = Test-AwayComposeImageStale -RepoRoot $repoRoot -Service 'a-way-web' -WatchPaths @(
    'a-way-web\package.json', 'a-way-web\package-lock.json', 'a-way-web\Dockerfile',
    'a-way-web\src', 'a-way-web\index.html', 'a-way-web\vite.config.ts', 'a-way-web\nginx.conf'
)

$doBuild = $true
if ($SkipBuild) {
    $doBuild = $false
} elseif (-not $ForceBuild -and -not $coreStale -and -not $webStale) {
    $doBuild = $false
}

$buildNumber = $null
if ($doBuild) {
    $buildNumber = Bump-BuildNumber -RepoRoot $repoRoot
} elseif (Test-Path (Join-Path $repoRoot 'BUILD_NUMBER')) {
    $buildNumber = (Get-Content (Join-Path $repoRoot 'BUILD_NUMBER') -Raw).Trim()
} else {
    $buildNumber = '0'
}

$logs = Join-Path $PSScriptRoot 'logs'
$env:BUILD_NUMBER = "$buildNumber"
$env:DOCKER_BUILDKIT = '1'
if ($doBuild) {
    Write-Output "Reconstruyendo e iniciando a-way-core y a-way-web con BUILD_NUMBER=$buildNumber (postgres no se toca)..."
    docker compose build --pull=false a-way-core a-way-web
    if ($LASTEXITCODE -ne 0) {
        if (-not $internet) {
            throw 'La compilación offline falló. Falta una imagen base, una capa o una dependencia en la caché local. El túnel no bloquea el arranque; esa dependencia necesita estar disponible localmente.'
        }
        throw 'docker compose build --pull=false a-way-core a-way-web falló.'
    }
    docker compose up -d --no-deps --pull never a-way-core a-way-web
    if ($LASTEXITCODE -ne 0) {
        throw 'docker compose up -d --no-deps a-way-core a-way-web falló.'
    }
} else {
    Write-Output "Imágenes al día; reinicio rápido sin --build (usa -ForceBuild para forzar). BUILD_NUMBER=$buildNumber"
    docker compose up -d --no-deps --pull never a-way-core a-way-web
    if ($LASTEXITCODE -ne 0) {
        throw 'docker compose up -d --no-deps a-way-core a-way-web falló.'
    }
}

if (-not (Wait-AwayApiHealth -Attempts 45 -DelaySec 2 -TimeoutSec 3)) {
    docker compose logs --tail 40 a-way-core
    throw 'La API no respondió UP a tiempo.'
}

$null = Start-AwayFfmpeg -RepoRoot $repoRoot
$tunnel = Start-AwayCloudflaredTunnel -RepoRoot $repoRoot -LogsDir $logs -TargetUrl 'http://localhost:8080'
Start-AwayCloudflaredGuard -RepoRoot $repoRoot

if ($tunnel.Available -and $internet) {
    $coreKey = docker inspect a-way-a-way-core-1 --format '{{range .Config.Env}}{{println .}}{{end}}' 2>$null |
        Where-Object { $_ -like 'APP_CIFRADO_LLAVE=*' } |
        Select-Object -First 1
    if (-not $coreKey -or $coreKey -eq 'APP_CIFRADO_LLAVE=') {
        Write-Output 'a-way-core quedó sin APP_CIFRADO_LLAVE; recreando solo ese contenedor con la llave local...'
        docker compose up -d --no-deps --force-recreate --pull never a-way-core
        if (-not (Wait-AwayApiHealth -Attempts 45 -DelaySec 2 -TimeoutSec 3)) {
            docker compose logs --tail 40 a-way-core
            throw 'La API no respondió UP después de restaurar APP_CIFRADO_LLAVE.'
        }
    }
}

docker compose ps
Write-Output "BUILD_NUMBER=$buildNumber"
Write-Output "version=$((Get-Date).ToString('yyyy.MM.dd')).$buildNumber"
Write-Output "build=$( if ($doBuild) { 'full' } else { 'skip' } )"
Write-Output 'pantalla https://away'
Write-Output 'api http://localhost:8080/api/health'
Write-Output "internet=$(if ($internet) { 'si' } else { 'no' })"
Write-Output "tunnel $($tunnel.TunnelUrl)"
Write-Output "tiktok-redirect $($tunnel.RedirectUri)"
if ($tunnel.Available -and -not $tunnel.Reused) {
    Write-Output 'Si el tunnel es nuevo o cambió, actualiza el Redirect URI en TikTok Developers con tiktok-redirect.'
}
if (-not $tunnel.Available) {
    Write-Output 'El túnel de TikTok no está disponible.'
}
Write-Output 'postgres no se tocó'
