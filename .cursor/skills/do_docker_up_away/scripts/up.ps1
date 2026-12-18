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
$buildNumber = Bump-BuildNumber -RepoRoot $repoRoot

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

# Vite y Nginx no pueden compartir el 443. Si hay un Vite local, detenerlo antes.
Get-CimInstance Win32_Process -Filter "Name = 'node.exe'" -ErrorAction SilentlyContinue |
    Where-Object { $_.CommandLine -match 'vite' } |
    ForEach-Object {
        Write-Output "Deteniendo Vite pid=$($_.ProcessId)"
        Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
    }

# La API local de Maven también pelea por el 8080.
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

$logs = Join-Path $PSScriptRoot 'logs'
$null = Start-AwayFfmpeg -RepoRoot $repoRoot
$tunnel = Start-AwayCloudflaredTunnel -RepoRoot $repoRoot -LogsDir $logs -TargetUrl 'http://localhost:8080'
Start-AwayCloudflaredGuard -RepoRoot $repoRoot

Write-Output "Reconstruyendo e iniciando solo a-way-core y a-way-web con BUILD_NUMBER=$buildNumber (postgres no se toca)..."
docker compose up --build -d --no-deps a-way-core a-way-web
if ($LASTEXITCODE -ne 0) {
    throw 'docker compose up --build -d --no-deps a-way-core a-way-web falló.'
}

$ok = $false
for ($i = 1; $i -le 36; $i++) {
    try {
        $respuesta = Invoke-WebRequest -Uri 'http://localhost:8080/api/health' -UseBasicParsing -TimeoutSec 5
        if ($respuesta.StatusCode -eq 200 -and $respuesta.Content -match '"status"\s*:\s*"UP"') {
            Write-Output "api $($respuesta.Content)"
            $ok = $true
            break
        }
    } catch {
        Write-Output "api-wait $i"
    }
    Start-Sleep -Seconds 5
}
if (-not $ok) {
    docker compose logs --tail 40 a-way-core
    throw 'La API no respondió UP a tiempo.'
}

docker compose ps
Write-Output "BUILD_NUMBER=$buildNumber"
Write-Output "version=$((Get-Date).ToString('yyyy.MM.dd')).$buildNumber"
Write-Output 'pantalla https://away'
Write-Output 'api http://localhost:8080/api/health'
Write-Output "tunnel $($tunnel.TunnelUrl)"
Write-Output "tiktok-redirect $($tunnel.RedirectUri)"
Write-Output 'Si el tunnel es nuevo o cambió, actualiza el Redirect URI en TikTok Developers con tiktok-redirect.'
Write-Output 'postgres no se tocó'
