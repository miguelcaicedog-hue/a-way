# Valida y, si hace falta, levanta el túnel de TikTok.
# No depende de Cursor. Ejecutar desde la raíz del repositorio:
#   powershell -File scripts/tiktok-tunel.ps1
#   powershell -File scripts/tiktok-tunel.ps1 -SoloValidar

param(
    [switch]$SoloValidar
)

$ErrorActionPreference = 'Stop'
$repoRoot = Resolve-Path (Join-Path $PSScriptRoot '..')
Set-Location $repoRoot

$containerName = 'away-cloudflared'
$urlFile = Join-Path $repoRoot '.tiktok-tunnel-url'
$envFile = Join-Path $repoRoot '.env'
$corsBase = 'https://away,https://localhost,http://away,http://localhost'

function Invoke-DockerQuiet {
    param([Parameter(Mandatory = $true)][string[]]$DockerArgs)
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $output = & docker @DockerArgs 2>&1
        return @{
            ExitCode = $LASTEXITCODE
            Output   = ($output | Out-String)
        }
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Test-AwayInternet {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect('1.1.1.1', 443, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne(4000, $false)) {
            return $false
        }
        $client.EndConnect($async)
        return [bool]$client.Connected
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

function Get-TunnelUrlFromLogs {
    $result = Invoke-DockerQuiet -DockerArgs @('logs', $containerName)
    $matchesUrl = [regex]::Matches($result.Output, 'https://[a-zA-Z0-9-]+\.trycloudflare\.com')
    if ($matchesUrl.Count -eq 0) {
        return $null
    }
    return $matchesUrl[$matchesUrl.Count - 1].Value.TrimEnd('/')
}

function Test-CloudflaredRunning {
    $result = Invoke-DockerQuiet -DockerArgs @('inspect', '-f', '{{.State.Running}}', $containerName)
    return ($result.Output.Trim() -eq 'true')
}

function Test-CloudflaredLogsHealthy {
    $result = Invoke-DockerQuiet -DockerArgs @('logs', '--tail', '80', $containerName)
    $texto = $result.Output
    if ([string]::IsNullOrWhiteSpace($texto)) {
        return $false
    }
    if ($texto -match 'Tunnel not found|Unauthorized:\s*Tunnel not found') {
        return $false
    }
    return ($texto -match 'Registered tunnel connection|Connected to Cloudflare|INF.*trycloudflare\.com')
}

function Get-HttpCode {
    param([Parameter(Mandatory = $true)][string]$Uri)
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $code = & curl.exe -s -o NUL -w '%{http_code}' --connect-timeout 8 --max-time 15 $Uri 2>$null
        if ($LASTEXITCODE -ne 0 -and [string]::IsNullOrWhiteSpace($code)) {
            return '000'
        }
        if ([string]::IsNullOrWhiteSpace($code)) {
            return '000'
        }
        return $code.Trim()
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Test-TunnelReachable {
    param([Parameter(Mandatory = $true)][string]$TunnelUrl)
    $code = Get-HttpCode -Uri ($TunnelUrl.TrimEnd('/') + '/api/health')
    return ($code -ne '000')
}

function Test-TunnelHealthy {
    param([string]$TunnelUrl)
    if (-not (Test-CloudflaredRunning)) {
        return $false
    }
    if ([string]::IsNullOrWhiteSpace($TunnelUrl)) {
        return $false
    }
    if (-not (Test-CloudflaredLogsHealthy)) {
        return $false
    }
    return (Test-TunnelReachable -TunnelUrl $TunnelUrl)
}

function Get-CoreContainerId {
    $result = Invoke-DockerQuiet -DockerArgs @('compose', 'ps', '-q', 'a-way-core')
    $id = ($result.Output -split '\r?\n' | Where-Object { $_.Trim() } | Select-Object -First 1)
    if ($id) {
        return $id.Trim()
    }
    $fallback = Invoke-DockerQuiet -DockerArgs @('ps', '-q', '--filter', 'name=a-way-core')
    $id = ($fallback.Output -split '\r?\n' | Where-Object { $_.Trim() } | Select-Object -First 1)
    if ($id) {
        return $id.Trim()
    }
    return $null
}

function Get-ContainerEnvValue {
    param(
        [Parameter(Mandatory = $true)][string]$ContainerId,
        [Parameter(Mandatory = $true)][string]$Name
    )
    $result = Invoke-DockerQuiet -DockerArgs @('inspect', '-f', '{{range .Config.Env}}{{println .}}{{end}}', $ContainerId)
    $line = ($result.Output -split '\r?\n' | Where-Object { $_ -like "$Name=*" } | Select-Object -First 1)
    if (-not $line) {
        return ''
    }
    return $line.Substring($Name.Length + 1)
}

function Get-EncryptionKey {
    foreach ($scope in @('Process', 'User', 'Machine')) {
        $value = [System.Environment]::GetEnvironmentVariable('APP_CIFRADO_LLAVE', $scope)
        if ($value) {
            return $value
        }
    }
    $cid = Get-CoreContainerId
    if ($cid) {
        $fromCore = Get-ContainerEnvValue -ContainerId $cid -Name 'APP_CIFRADO_LLAVE'
        if ($fromCore) {
            return $fromCore
        }
    }
    return $null
}

function Set-EnvFileValue {
    param(
        [Parameter(Mandatory = $true)][string]$Path,
        [Parameter(Mandatory = $true)][string]$Name,
        [Parameter(Mandatory = $true)][string]$Value
    )
    if (-not (Test-Path $Path)) {
        return
    }
    $lines = Get-Content -Path $Path
    $found = $false
    $updated = foreach ($line in $lines) {
        if ($line -match "^$([regex]::Escape($Name))=") {
            $found = $true
            "$Name=$Value"
        } else {
            $line
        }
    }
    if (-not $found) {
        $updated = @($updated) + "$Name=$Value"
    }
    $utf8 = New-Object System.Text.UTF8Encoding $false
    [System.IO.File]::WriteAllLines($Path, [string[]]$updated, $utf8)
}

function Wait-CoreHealth {
    $deadline = (Get-Date).AddSeconds(90)
    while ((Get-Date) -lt $deadline) {
        $code = Get-HttpCode -Uri 'http://localhost:8080/api/health'
        if ($code -eq '200') {
            return $true
        }
        Start-Sleep -Seconds 2
    }
    return $false
}

function Write-Status {
    param(
        [string]$TunnelUrl,
        [bool]$Healthy,
        [string]$CoreRedirect,
        [string]$ExpectedRedirect
    )
    Write-Output "tunnel=$(if ($TunnelUrl) { $TunnelUrl } else { 'no disponible' })"
    Write-Output "tiktok-redirect=$(if ($ExpectedRedirect) { $ExpectedRedirect } else { 'no disponible' })"
    Write-Output "tunel-sano=$(if ($Healthy) { 'si' } else { 'no' })"
    if ($CoreRedirect) {
        Write-Output "core-redirect=$CoreRedirect"
        $alineado = ($CoreRedirect -eq $ExpectedRedirect)
        Write-Output "core-alineado=$(if ($alineado) { 'si' } else { 'no' })"
    } else {
        Write-Output 'core-redirect=no disponible'
        Write-Output 'core-alineado=n/a'
    }
}

if (-not (Test-Path 'docker-compose.yml')) {
    throw 'No está docker-compose.yml. Ejecuta el script desde la raíz del repositorio a-way.'
}

$compose = Invoke-DockerQuiet -DockerArgs @('compose', 'version')
if ($compose.ExitCode -ne 0) {
    throw 'Docker Compose no respondió. Comprueba que Docker Desktop esté en ejecución.'
}

$internet = Test-AwayInternet
Write-Output "internet=$(if ($internet) { 'si' } else { 'no' })"

if (-not $SoloValidar) {
    if (-not $internet) {
        Write-Output 'Sin internet: no se recrea el túnel. La aplicación local continúa.'
    } else {
        $up = Invoke-DockerQuiet -DockerArgs @('compose', 'up', '-d', '--pull', 'never', 'ffmpeg', 'cloudflared', 'cloudflared-guard')
        if ($up.ExitCode -ne 0) {
            Write-Output $up.Output.Trim()
            throw 'No se pudieron levantar ffmpeg, cloudflared y cloudflared-guard.'
        }
    }
}

$url = Get-TunnelUrlFromLogs
$healthy = Test-TunnelHealthy -TunnelUrl $url

if (-not $healthy -and -not $SoloValidar) {
    if (-not $internet) {
        Write-Output 'El túnel de TikTok no está disponible.'
    } else {
        Write-Output 'Túnel ausente o muerto; recreando away-cloudflared...'
        Invoke-DockerQuiet -DockerArgs @('compose', 'stop', 'cloudflared') | Out-Null
        Invoke-DockerQuiet -DockerArgs @('rm', '-f', $containerName) | Out-Null
        $recreate = Invoke-DockerQuiet -DockerArgs @('compose', 'up', '-d', '--pull', 'never', 'cloudflared')
        if ($recreate.ExitCode -ne 0) {
            Write-Output $recreate.Output.Trim()
            throw 'No se pudo recrear away-cloudflared.'
        }

        $deadline = (Get-Date).AddSeconds(40)
        $url = $null
        while ((Get-Date) -lt $deadline) {
            if (Test-CloudflaredRunning) {
                $url = Get-TunnelUrlFromLogs
                if ($url -and (Test-CloudflaredLogsHealthy) -and (Test-TunnelReachable -TunnelUrl $url)) {
                    break
                }
            }
            Start-Sleep -Seconds 2
        }
        $healthy = Test-TunnelHealthy -TunnelUrl $url
    }
}

$expectedRedirect = $null
$coreRedirect = $null
$cid = Get-CoreContainerId
if ($cid) {
    $coreRedirect = Get-ContainerEnvValue -ContainerId $cid -Name 'TIKTOK_REDIRECT_URI'
}

if ($healthy -and $url) {
    $expectedRedirect = "$url/api/tiktok/oauth/callback"
    $cors = "$corsBase,$url"
    if (-not $SoloValidar) {
        Set-Content -Path $urlFile -Value $url -NoNewline -Encoding ascii
        Set-EnvFileValue -Path $envFile -Name 'TIKTOK_REDIRECT_URI' -Value $expectedRedirect
        Set-EnvFileValue -Path $envFile -Name 'APP_CORS_ALLOWED_ORIGINS' -Value $cors

        $coreRunning = $false
        if ($cid) {
            $state = Invoke-DockerQuiet -DockerArgs @('inspect', '-f', '{{.State.Running}}', $cid)
            $coreRunning = ($state.Output.Trim() -eq 'true')
        }

        if ($coreRunning -and ($coreRedirect -ne $expectedRedirect)) {
            $key = Get-EncryptionKey
            if (-not $key) {
                Write-Output 'aviso: no se encontró APP_CIFRADO_LLAVE; no se recrea a-way-core.'
            } else {
                Write-Output 'Recreando a-way-core con el Redirect URI del túnel actual...'
                $env:APP_CIFRADO_LLAVE = $key
                $env:TIKTOK_REDIRECT_URI = $expectedRedirect
                $env:APP_CORS_ALLOWED_ORIGINS = $cors
                $coreUp = Invoke-DockerQuiet -DockerArgs @('compose', 'up', '-d', '--no-deps', '--force-recreate', '--pull', 'never', 'a-way-core')
                if ($coreUp.ExitCode -ne 0) {
                    Write-Output $coreUp.Output.Trim()
                    throw 'No se pudo recrear a-way-core con el Redirect URI nuevo.'
                }
                if (-not (Wait-CoreHealth)) {
                    throw 'a-way-core no respondió UP después de actualizar el Redirect URI.'
                }
                $cid = Get-CoreContainerId
                if ($cid) {
                    $coreRedirect = Get-ContainerEnvValue -ContainerId $cid -Name 'TIKTOK_REDIRECT_URI'
                }
            }
        } elseif (-not $coreRunning) {
            Write-Output 'a-way-core no está en Docker. Si usas Maven, reinicia la API con TIKTOK_REDIRECT_URI y APP_CORS_ALLOWED_ORIGINS de este arranque.'
        }
    }
}

Write-Status -TunnelUrl $url -Healthy $healthy -CoreRedirect $coreRedirect -ExpectedRedirect $expectedRedirect

if ($healthy -and $expectedRedirect -and $coreRedirect -and ($coreRedirect -ne $expectedRedirect)) {
    Write-Output 'El túnel responde, pero a-way-core todavía tiene un Redirect URI distinto. Vuelve a ejecutar sin -SoloValidar.'
}

if ($healthy -and $url) {
    Write-Output 'Si el tunnel es nuevo o cambió, actualiza el Redirect URI en TikTok Developers con tiktok-redirect.'
    if ($SoloValidar -and $coreRedirect -and ($coreRedirect -ne $expectedRedirect)) {
        exit 1
    }
    exit 0
}

Write-Output 'El túnel de TikTok no está disponible. Revisa Docker Desktop, internet y: docker logs away-cloudflared'
exit 1
