# Requiere Invoke-DockerQuiet (p. ej. tras dot-source de Start-CloudflaredTunnel.ps1).

function Start-AwayCloudflaredGuard {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot
    )

    Push-Location $RepoRoot
    try {
        if (-not (Test-AwayInternet)) {
            $running = Invoke-DockerQuiet -Args @('inspect', '-f', '{{.State.Running}}', 'away-cloudflared-guard')
            if ($running.Output.Trim() -eq 'true') {
                $stop = Invoke-DockerQuiet -Args @('stop', 'away-cloudflared-guard')
                Write-Output $stop.Output.Trim()
                Write-Output 'Sin internet: se detuvo away-cloudflared-guard para que no recree el túnel ni a-way-core.'
            } else {
                Write-Output 'Sin internet: no se inicia cloudflared-guard. El túnel de TikTok no está disponible.'
            }
            return
        }

        $result = Invoke-DockerQuiet -Args @('compose', 'up', '-d', '--pull', 'never', 'cloudflared-guard')
        Write-Output $result.Output.Trim()
        if ($result.ExitCode -ne 0) {
            Write-Output 'Aviso: no se pudo iniciar cloudflared-guard. La aplicación local continúa.'
            return
        }
        Write-Output 'cloudflared-guard=away-cloudflared-guard'
    } finally {
        Pop-Location
    }
}
