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

function Get-AwayCloudflaredUrlFromLogs {
    param([string]$ContainerName = 'away-cloudflared')

    $result = Invoke-DockerQuiet -Args @('logs', $ContainerName)
    if ($result.Output -match 'https://[a-zA-Z0-9-]+\.trycloudflare\.com') {
        return $Matches[0].TrimEnd('/')
    }
    return $null
}

function Test-AwayCloudflaredRunning {
    param([string]$ContainerName = 'away-cloudflared')

    $result = Invoke-DockerQuiet -Args @('inspect', '-f', '{{.State.Running}}', $ContainerName)
    $estado = $result.Output.Trim()
    return ($estado -eq 'true')
}

function Start-AwayCloudflaredTunnel {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot,
        [Parameter(Mandatory = $true)]
        [string]$LogsDir,
        [string]$TargetUrl = 'http://host.docker.internal:8080',
        [string]$ContainerName = 'away-cloudflared'
    )

    Push-Location $RepoRoot
    try {
        $composeVersion = Invoke-DockerQuiet -Args @('compose', 'version')
        if ($composeVersion.ExitCode -ne 0) {
            throw 'Docker Compose no respondió. Comprueba que Docker Desktop esté en ejecución (cloudflared corre como contenedor).'
        }

        # Evitar túneles viejos del binario en Windows.
        Stop-AwayCloudflaredHost

        New-Item -ItemType Directory -Force -Path $LogsDir | Out-Null
        $outLog = Join-Path $LogsDir 'cloudflared.docker.log'

        $url = $null
        if (Test-AwayCloudflaredRunning -ContainerName $ContainerName) {
            Write-Output "cloudflared ya está en marcha ($ContainerName); reutilizando túnel"
            $url = Get-AwayCloudflaredUrlFromLogs -ContainerName $ContainerName
        }

        if (-not $url) {
            Write-Output "Iniciando cloudflared (Docker) tunnel --url $TargetUrl ..."
            # Recrear para obtener URL limpia si estaba caído o sin URL parseable.
            cmd /c "docker compose stop cloudflared >nul 2>&1"
            cmd /c "docker rm -f $ContainerName >nul 2>&1"
            $up = Invoke-DockerQuiet -Args @('compose', 'up', '-d', 'cloudflared')
            Write-Output $up.Output.Trim()
            if ($up.ExitCode -ne 0) {
                throw 'No se pudo iniciar el servicio cloudflared (docker compose up -d cloudflared).'
            }

            for ($i = 1; $i -le 40; $i++) {
                if (-not (Test-AwayCloudflaredRunning -ContainerName $ContainerName)) {
                    $failLogs = Invoke-DockerQuiet -Args @('logs', '--tail', '40', $ContainerName)
                    Write-Output $failLogs.Output.Trim()
                    throw "El contenedor $ContainerName no quedó en ejecución. Revisa: docker logs $ContainerName"
                }
                $url = Get-AwayCloudflaredUrlFromLogs -ContainerName $ContainerName
                if ($url) {
                    break
                }
                Write-Output "tunnel-wait $i"
                Start-Sleep -Seconds 2
            }
        }

        if (-not $url) {
            $failLogs = Invoke-DockerQuiet -Args @('logs', '--tail', '40', $ContainerName)
            Set-Content -Path $outLog -Value $failLogs.Output -Encoding utf8
            Write-Output $failLogs.Output.Trim()
            throw "No se obtuvo la URL pública de cloudflared. Revisa docker logs $ContainerName o $outLog"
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

        return [pscustomobject]@{
            ContainerName = $ContainerName
            TunnelUrl     = $url
            RedirectUri   = $redirect
            Cors          = $cors
        }
    } finally {
        Pop-Location
    }
}
