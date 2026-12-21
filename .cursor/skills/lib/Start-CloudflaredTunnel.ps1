function Stop-AwayCloudflaredHost {
    Get-CimInstance Win32_Process -Filter "Name = 'cloudflared.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match 'tunnel\s+--url' } |
        ForEach-Object {
            Write-Output "Deteniendo cloudflared (host) pid=$($_.ProcessId)"
            Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
        }
}

function Invoke-DockerQuiet {
    param(
        [Parameter(Mandatory = $true)]
        [string[]]$Args
    )
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $output = & docker @Args 2>&1
        return @{
            ExitCode = $LASTEXITCODE
            Output   = ($output | Out-String)
        }
    } finally {
        $ErrorActionPreference = $prev
    }
}

function New-AwayTunnelUnavailable {
    param([string]$ContainerName = 'away-cloudflared')
    return [pscustomobject]@{
        ContainerName = $ContainerName
        TunnelUrl     = 'no disponible'
        RedirectUri   = 'no disponible'
        Cors          = ''
        Reused        = $true
        Available     = $false
    }
}

function Get-AwayCloudflaredUrlFromLogs {
    param([string]$ContainerName = 'away-cloudflared')

    $result = Invoke-DockerQuiet -Args @('logs', $ContainerName)
    $matchesUrl = [regex]::Matches($result.Output, 'https://[a-zA-Z0-9-]+\.trycloudflare\.com')
    if ($matchesUrl.Count -eq 0) {
        return $null
    }
    return $matchesUrl[$matchesUrl.Count - 1].Value.TrimEnd('/')
}

function Test-AwayCloudflaredRunning {
    param([string]$ContainerName = 'away-cloudflared')

    $result = Invoke-DockerQuiet -Args @('inspect', '-f', '{{.State.Running}}', $ContainerName)
    $estado = $result.Output.Trim()
    return ($estado -eq 'true')
}

function Test-AwayCloudflaredLogsHealthy {
    param([string]$ContainerName = 'away-cloudflared')

    $result = Invoke-DockerQuiet -Args @('logs', '--tail', '80', $ContainerName)
    $texto = $result.Output
    if ([string]::IsNullOrWhiteSpace($texto)) {
        return $false
    }

    # Quick tunnel caducado / huérfano: el contenedor sigue Up pero Cloudflare ya no tiene el túnel.
    if ($texto -match 'Tunnel not found|Unauthorized:\s*Tunnel not found|failed to sufficiently increase receive buffer') {
        if ($texto -match 'Tunnel not found|Unauthorized:\s*Tunnel not found') {
            return $false
        }
    }

    return ($texto -match 'Registered tunnel connection|Connected to Cloudflare|INF.*trycloudflare\.com')
}

function Test-AwayCloudflaredUrlReachable {
    param(
        [Parameter(Mandatory = $true)]
        [string]$TunnelUrl
    )

    $probe = $TunnelUrl.TrimEnd('/') + '/api/health'
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        try {
            $response = Invoke-WebRequest -Uri $probe -UseBasicParsing -TimeoutSec 5
            # Cualquier HTTP significa que el edge/túnel responde (API puede estar aún arrancando).
            return ($null -ne $response.StatusCode)
        } catch {
            $resp = $_.Exception.Response
            if ($null -ne $resp) {
                return $true
            }
            $msg = $_.Exception.Message
            if ($msg -match 'resolv|nombre remoto|Name or service not known|No such host|ERR_NAME_NOT_RESOLVED|timed out|tiempo de espera') {
                return $false
            }
            # Conexión rechazada / reset hacia el origen: el hostname del túnel sí resolvió.
            if ($msg -match 'connection|conexión|actively refused|reset') {
                return $true
            }
            return $false
        }
    } finally {
        $ErrorActionPreference = $prev
    }
}

function Test-AwayCloudflaredHealthy {
    param(
        [string]$ContainerName = 'away-cloudflared',
        [string]$TunnelUrl
    )

    if (-not (Test-AwayCloudflaredRunning -ContainerName $ContainerName)) {
        return $false
    }
    if ([string]::IsNullOrWhiteSpace($TunnelUrl)) {
        return $false
    }
    if (-not (Test-AwayCloudflaredLogsHealthy -ContainerName $ContainerName)) {
        return $false
    }
    return (Test-AwayCloudflaredUrlReachable -TunnelUrl $TunnelUrl)
}

function Start-AwayCloudflaredTunnel {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot,
        [Parameter(Mandatory = $true)]
        [string]$LogsDir,
        [string]$TargetUrl = 'http://host.docker.internal:8080',
        [string]$ContainerName = 'away-cloudflared',
        [int]$TimeoutSec = 20
    )

    if (-not (Test-AwayInternet)) {
        Write-Output 'Sin internet: el túnel de TikTok no está disponible. La aplicación local continúa.'
        return (New-AwayTunnelUnavailable -ContainerName $ContainerName)
    }

    Push-Location $RepoRoot
    try {
        $composeVersion = Invoke-DockerQuiet -Args @('compose', 'version')
        if ($composeVersion.ExitCode -ne 0) {
            Write-Output 'Aviso: Docker Compose no respondió para el túnel de TikTok. La aplicación local continúa.'
            return (New-AwayTunnelUnavailable -ContainerName $ContainerName)
        }

        # Evitar túneles viejos del binario en Windows.
        Stop-AwayCloudflaredHost

        New-Item -ItemType Directory -Force -Path $LogsDir | Out-Null
        $outLog = Join-Path $LogsDir 'cloudflared.docker.log'
        $deadline = (Get-Date).AddSeconds($TimeoutSec)

        $url = $null
        $reused = $false
        if (Test-AwayCloudflaredRunning -ContainerName $ContainerName) {
            $candidate = Get-AwayCloudflaredUrlFromLogs -ContainerName $ContainerName
            if ($candidate -and (Test-AwayCloudflaredHealthy -ContainerName $ContainerName -TunnelUrl $candidate)) {
                Write-Output "cloudflared ya está en marcha ($ContainerName) y el túnel responde; reutilizando"
                $url = $candidate
                $reused = $true
            } else {
                Write-Output "cloudflared está Up pero el túnel no responde (o caducó); recreando para obtener URL nueva..."
            }
        }

        if (-not $url) {
            Write-Output "Iniciando cloudflared (Docker) tunnel --url $TargetUrl ..."
            cmd /c "docker compose stop cloudflared >nul 2>&1"
            cmd /c "docker rm -f $ContainerName >nul 2>&1"
            $up = Invoke-DockerQuiet -Args @('compose', 'up', '-d', '--pull', 'never', 'cloudflared')
            Write-Output $up.Output.Trim()
            if ($up.ExitCode -ne 0) {
                Write-Output 'Aviso: no se pudo iniciar cloudflared. El túnel de TikTok no está disponible; la aplicación local continúa.'
                return (New-AwayTunnelUnavailable -ContainerName $ContainerName)
            }

            $i = 0
            while ((Get-Date) -lt $deadline) {
                $i++
                if (-not (Test-AwayCloudflaredRunning -ContainerName $ContainerName)) {
                    $failLogs = Invoke-DockerQuiet -Args @('logs', '--tail', '40', $ContainerName)
                    Write-Output $failLogs.Output.Trim()
                    Write-Output "Aviso: el contenedor $ContainerName no quedó en ejecución. El túnel de TikTok no está disponible; la aplicación local continúa."
                    return (New-AwayTunnelUnavailable -ContainerName $ContainerName)
                }
                $url = Get-AwayCloudflaredUrlFromLogs -ContainerName $ContainerName
                if ($url -and (Test-AwayCloudflaredLogsHealthy -ContainerName $ContainerName)) {
                    if (Test-AwayCloudflaredUrlReachable -TunnelUrl $url) {
                        break
                    }
                    Write-Output "tunnel-dns-wait $i ($url)"
                } elseif ($url) {
                    Write-Output "tunnel-wait $i (url en logs, esperando registro)"
                } else {
                    Write-Output "tunnel-wait $i"
                }
                Start-Sleep -Seconds 1
            }
        }

        if (-not $url) {
            $failLogs = Invoke-DockerQuiet -Args @('logs', '--tail', '40', $ContainerName)
            Set-Content -Path $outLog -Value $failLogs.Output -Encoding utf8
            Write-Output $failLogs.Output.Trim()
            Write-Output "Aviso: no se obtuvo la URL pública de cloudflared en $TimeoutSec segundos. El túnel de TikTok no está disponible; la aplicación local continúa."
            return (New-AwayTunnelUnavailable -ContainerName $ContainerName)
        }

        if (-not $reused) {
            $ok = $false
            while ((Get-Date) -lt $deadline) {
                if (Test-AwayCloudflaredUrlReachable -TunnelUrl $url) {
                    $ok = $true
                    break
                }
                Write-Output 'tunnel-ready-wait'
                Start-Sleep -Seconds 1
            }
            if (-not $ok) {
                Write-Output "Aviso: el túnel $url aún no responde por HTTP dentro de $TimeoutSec segundos; se usará igual si ya quedó registrado."
            }
        }

        $allLogs = Invoke-DockerQuiet -Args @('logs', $ContainerName)
        Set-Content -Path $outLog -Value $allLogs.Output -Encoding utf8

        $redirect = "$url/api/tiktok/oauth/callback"
        $corsBase = 'https://away,https://localhost,http://away,http://localhost'
        $cors = "$corsBase,$url"

        $env:TIKTOK_REDIRECT_URI = $redirect
        $env:APP_CORS_ALLOWED_ORIGINS = $cors

        $urlFile = Join-Path $RepoRoot '.tiktok-tunnel-url'
        Set-Content -Path $urlFile -Value $url -NoNewline -Encoding ascii

        Write-Output "cloudflared-container=$ContainerName"
        Write-Output "tunnel $url"
        Write-Output "tiktok-redirect $redirect"
        Write-Output "cors $cors"
        if (-not $reused) {
            Write-Output "Si el tunnel es nuevo o cambió, actualiza el Redirect URI en TikTok Developers con tiktok-redirect."
        }

        return [pscustomobject]@{
            ContainerName = $ContainerName
            TunnelUrl     = $url
            RedirectUri   = $redirect
            Cors          = $cors
            Reused        = $reused
            Available     = $true
        }
    } catch {
        Write-Output "Aviso: el túnel de TikTok no quedó disponible ($($_.Exception.Message)). La aplicación local continúa."
        return (New-AwayTunnelUnavailable -ContainerName $ContainerName)
    } finally {
        Pop-Location
    }
}
