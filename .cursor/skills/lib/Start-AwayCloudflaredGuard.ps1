# Requiere Invoke-DockerQuiet (p. ej. tras dot-source de Start-CloudflaredTunnel.ps1).

function Start-AwayCloudflaredGuard {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot
    )

    Push-Location $RepoRoot
    try {
        $result = Invoke-DockerQuiet -Args @('compose', 'up', '-d', 'cloudflared-guard')
        Write-Output $result.Output.Trim()
        if ($result.ExitCode -ne 0) {
            throw 'No se pudo iniciar cloudflared-guard (docker compose up -d cloudflared-guard).'
        }
        Write-Output 'cloudflared-guard=away-cloudflared-guard'
    } finally {
        Pop-Location
    }
}
