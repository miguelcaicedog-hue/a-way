param(
    [switch]$ForceRestart
)

$ErrorActionPreference = 'Stop'
$repoRoot = Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..')
Set-Location $repoRoot

if (-not (Test-Path 'docker-compose.yml')) {
    throw 'No está docker-compose.yml. Ejecuta la skill desde la raíz del repositorio a-way.'
}
if (-not (Test-Path 'a-way-core\pom.xml')) {
    throw 'No está a-way-core. Comprueba la raíz del repositorio.'
}
if (-not (Test-Path 'a-way-web\package.json')) {
    throw 'No está a-way-web. Comprueba la raíz del repositorio.'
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
} else {
    Write-Output 'internet=no'
    Write-Output 'Sin internet: Maven usa el repositorio local. El túnel de TikTok quedará sin funcionar.'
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

function Import-AwayDotEnv([string]$path) {
    if (-not (Test-Path $path)) {
        return
    }
    Get-Content $path | ForEach-Object {
        $linea = $_.Trim()
        if ($linea -eq '' -or $linea.StartsWith('#')) {
            return
        }
        $igual = $linea.IndexOf('=')
        if ($igual -lt 1) {
            return
        }
        $nombre = $linea.Substring(0, $igual).Trim()
        $valor = $linea.Substring($igual + 1).Trim()
        if ($valor.StartsWith('"') -and $valor.EndsWith('"') -and $valor.Length -ge 2) {
            $valor = $valor.Substring(1, $valor.Length - 2)
        }
        if (-not [string]::IsNullOrWhiteSpace($nombre) -and -not [System.Environment]::GetEnvironmentVariable($nombre, 'Process')) {
            Set-Item -Path "Env:$nombre" -Value $valor
        }
    }
}

Import-AwayDotEnv (Join-Path $repoRoot '.env')
foreach ($nombreCorreo in @('SPRING_MAIL_HOST', 'SPRING_MAIL_PORT', 'SPRING_MAIL_USERNAME', 'SPRING_MAIL_PASSWORD', 'APP_MAIL_FROM')) {
    if ([System.Environment]::GetEnvironmentVariable($nombreCorreo, 'Process')) {
        continue
    }
    $valorCorreo = [System.Environment]::GetEnvironmentVariable($nombreCorreo, 'User')
    if (-not $valorCorreo) {
        $valorCorreo = [System.Environment]::GetEnvironmentVariable($nombreCorreo, 'Machine')
    }
    if ($valorCorreo) {
        Set-Item -Path "Env:$nombreCorreo" -Value $valorCorreo
    }
}

$logs = Join-Path $PSScriptRoot 'logs'
New-Item -ItemType Directory -Force -Path $logs | Out-Null
$apiOut = Join-Path $logs 'api.out.log'
$apiErr = Join-Path $logs 'api.err.log'
$webOut = Join-Path $logs 'web.out.log'
$webErr = Join-Path $logs 'web.err.log'

function Get-AwayMavenApiProcess {
    Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match 'a-way-core|spring-boot:run|AwayCoreApplication' }
}

function Get-AwayViteProcess {
    Get-CimInstance Win32_Process -Filter "Name = 'node.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match 'vite' }
}

$apiAlive = (Get-AwayMavenApiProcess) -and (Test-AwayApiHealthy)
$webAlive = $null -ne (Get-AwayViteProcess)

if (-not $ForceRestart -and $apiAlive -and $webAlive) {
    $buildNumber = if (Test-Path (Join-Path $repoRoot 'BUILD_NUMBER')) {
        (Get-Content (Join-Path $repoRoot 'BUILD_NUMBER') -Raw).Trim()
    } else { '0' }
    Write-Output "Maven y Vite ya están sanos; reutilizando (usa -ForceRestart para reiniciar). BUILD_NUMBER=$buildNumber"
    Write-Output "BUILD_NUMBER=$buildNumber"
    Write-Output "version=$((Get-Date).ToString('yyyy.MM.dd')).$buildNumber"
    Write-Output 'mode=reuse'
    $null = Start-AwayFfmpeg -RepoRoot $repoRoot
    $tunnel = Start-AwayCloudflaredTunnel -RepoRoot $repoRoot -LogsDir $logs -TargetUrl 'http://localhost:8080'
    Start-AwayCloudflaredGuard -RepoRoot $repoRoot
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
    exit 0
}

$buildNumber = Bump-BuildNumber -RepoRoot $repoRoot

# Liberar 8080/443 de contenedores Docker de API/web.
cmd /c "docker compose stop a-way-core a-way-web >nul 2>&1"

Get-AwayViteProcess | ForEach-Object {
    Write-Output "Deteniendo Vite pid=$($_.ProcessId)"
    Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
}

Get-AwayMavenApiProcess | ForEach-Object {
    Write-Output "Deteniendo API local pid=$($_.ProcessId)"
    Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
}

Remove-Item $apiOut, $apiErr, $webOut, $webErr -ErrorAction SilentlyContinue

$mvn = Get-Command mvn.cmd -ErrorAction SilentlyContinue
if (-not $mvn) { $mvn = Get-Command mvn -ErrorAction SilentlyContinue }
if (-not $mvn) { throw 'No se encontró mvn en el PATH.' }

$npm = Get-Command npm.cmd -ErrorAction SilentlyContinue
if (-not $npm) { $npm = Get-Command npm -ErrorAction SilentlyContinue }
if (-not $npm) { throw 'No se encontró npm en el PATH.' }

if (-not (Test-Path (Join-Path $repoRoot 'a-way-web\node_modules'))) {
    if (-not $internet) {
        throw 'Falta a-way-web\node_modules y no hay internet. Instala las dependencias cuando haya conexión.'
    }
}

$mavenArgs = @('-DskipTests', "-Dbuild.number=$buildNumber", 'spring-boot:run')
if (-not $internet) {
    $mavenArgs = @('-o') + $mavenArgs
}

Write-Output "Iniciando API con Maven (BUILD_NUMBER=$buildNumber)..."
$api = Start-Process -FilePath $mvn.Source `
    -ArgumentList $mavenArgs `
    -WorkingDirectory (Join-Path $repoRoot 'a-way-core') `
    -PassThru -NoNewWindow `
    -RedirectStandardOutput $apiOut `
    -RedirectStandardError $apiErr

Write-Output "Iniciando pantalla con Vite (BUILD_NUMBER=$buildNumber)..."
$web = Start-Process -FilePath $npm.Source `
    -ArgumentList @('run', 'dev') `
    -WorkingDirectory (Join-Path $repoRoot 'a-way-web') `
    -PassThru -NoNewWindow `
    -RedirectStandardOutput $webOut `
    -RedirectStandardError $webErr

Write-Output "api-pid=$($api.Id)"
Write-Output "web-pid=$($web.Id)"

$okApi = $false
for ($i = 1; $i -le 90; $i++) {
    if ($api.HasExited) {
        Get-Content $apiOut, $apiErr -ErrorAction SilentlyContinue | Select-Object -Last 40
        throw "La API terminó antes de tiempo (exit=$($api.ExitCode)). Revisa $apiOut / $apiErr"
    }
    if (Test-AwayApiHealthy -TimeoutSec 2) {
        try {
            $respuesta = Invoke-WebRequest -Uri 'http://localhost:8080/api/health' -UseBasicParsing -TimeoutSec 2
            Write-Output "api $($respuesta.Content)"
        } catch { }
        $okApi = $true
        break
    }
    Write-Output "api-wait $i"
    Start-Sleep -Seconds 2
}
if (-not $okApi) {
    Get-Content $apiOut, $apiErr -ErrorAction SilentlyContinue | Select-Object -Last 40
    throw "La API no respondió UP a tiempo. Revisa $apiOut / $apiErr"
}

$okWeb = $false
for ($i = 1; $i -le 30; $i++) {
    if ($web.HasExited) {
        Get-Content $webOut, $webErr -ErrorAction SilentlyContinue | Select-Object -Last 40
        throw "Vite terminó antes de tiempo (exit=$($web.ExitCode)). Revisa $webOut / $webErr"
    }
    $texto = ''
    if (Test-Path $webOut) { $texto += Get-Content $webOut -Raw -ErrorAction SilentlyContinue }
    if (Test-Path $webErr) { $texto += Get-Content $webErr -Raw -ErrorAction SilentlyContinue }
    if ($texto -match 'Local:\s+https://away' -or $texto -match 'ready in') {
        Write-Output 'web ready'
        $okWeb = $true
        break
    }
    Write-Output "web-wait $i"
    Start-Sleep -Seconds 1
}
if (-not $okWeb) {
    Get-Content $webOut, $webErr -ErrorAction SilentlyContinue | Select-Object -Last 40
    throw "Vite no quedó listo a tiempo. Revisa $webOut / $webErr"
}

$null = Start-AwayFfmpeg -RepoRoot $repoRoot
$tunnel = Start-AwayCloudflaredTunnel -RepoRoot $repoRoot -LogsDir $logs -TargetUrl 'http://localhost:8080'
Start-AwayCloudflaredGuard -RepoRoot $repoRoot

Write-Output "BUILD_NUMBER=$buildNumber"
Write-Output "version=$((Get-Date).ToString('yyyy.MM.dd')).$buildNumber"
Write-Output 'mode=restart'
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
