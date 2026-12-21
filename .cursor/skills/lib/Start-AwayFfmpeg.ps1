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

function Test-AwayFfmpegRunning {
    param([string]$ContainerName = 'away-ffmpeg')

    $result = Invoke-DockerQuiet -Args @('inspect', '-f', '{{.State.Running}}', $ContainerName)
    $estado = $result.Output.Trim()
    return ($estado -eq 'true')
}

function Start-AwayFfmpeg {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot,
        [string]$ContainerName = 'away-ffmpeg'
    )

    Push-Location $RepoRoot
    try {
        $composeVersion = Invoke-DockerQuiet -Args @('compose', 'version')
        if ($composeVersion.ExitCode -ne 0) {
            throw 'Docker Compose no respondió. Comprueba que Docker Desktop esté en ejecución (ffmpeg corre como contenedor).'
        }

        if (Test-AwayFfmpegRunning -ContainerName $ContainerName) {
            Write-Output "ffmpeg ya está en marcha ($ContainerName); reutilizando contenedor"
            return [pscustomobject]@{
                ContainerName = $ContainerName
                Started       = $false
            }
        }

        Write-Output "Iniciando ffmpeg (Docker) $ContainerName ..."
        $up = Invoke-DockerQuiet -Args @('compose', 'up', '-d', '--pull', 'never', 'ffmpeg')
        Write-Output $up.Output.Trim()
        if ($up.ExitCode -ne 0) {
            Write-Output 'Aviso: no se pudo iniciar ffmpeg. Si falta su imagen local y no hay internet, el procesamiento de videos de TikTok queda sin ese servicio. La aplicación local continúa.'
            return [pscustomobject]@{
                ContainerName = $ContainerName
                Started       = $false
            }
        }

        for ($i = 1; $i -le 20; $i++) {
            if (Test-AwayFfmpegRunning -ContainerName $ContainerName) {
                Write-Output "ffmpeg-container=$ContainerName"
                return [pscustomobject]@{
                    ContainerName = $ContainerName
                    Started       = $true
                }
            }
            Write-Output "ffmpeg-wait $i"
            Start-Sleep -Seconds 1
        }

        $failLogs = Invoke-DockerQuiet -Args @('logs', '--tail', '40', $ContainerName)
        Write-Output $failLogs.Output.Trim()
        Write-Output "Aviso: el contenedor $ContainerName no quedó en ejecución. La aplicación local continúa."
        return [pscustomobject]@{
            ContainerName = $ContainerName
            Started       = $false
        }
    } finally {
        Pop-Location
    }
}
