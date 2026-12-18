function Wait-AwayApiHealth {
    param(
        [string]$Url = 'http://localhost:8080/api/health',
        [int]$Attempts = 60,
        [int]$DelaySec = 2,
        [int]$TimeoutSec = 3
    )

    for ($i = 1; $i -le $Attempts; $i++) {
        try {
            $respuesta = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSec
            if ($respuesta.StatusCode -eq 200 -and $respuesta.Content -match '"status"\s*:\s*"UP"') {
                Write-Output "api $($respuesta.Content)"
                return $true
            }
        } catch {
            Write-Output "api-wait $i"
        }
        Start-Sleep -Seconds $DelaySec
    }
    return $false
}

function Test-AwayApiHealthy {
    param(
        [string]$Url = 'http://localhost:8080/api/health',
        [int]$TimeoutSec = 3
    )
    try {
        $respuesta = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutSec
        return ($respuesta.StatusCode -eq 200 -and $respuesta.Content -match '"status"\s*:\s*"UP"')
    } catch {
        return $false
    }
}

function Test-AwayComposeImageStale {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot,
        [Parameter(Mandatory = $true)]
        [string]$Service,
        [Parameter(Mandatory = $true)]
        [string[]]$WatchPaths
    )

    $imageName = "a-way-$Service"
    $prev = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $created = (& docker image inspect $imageName --format '{{.Created}}' 2>$null | Out-String).Trim()
        if (-not $created -or $LASTEXITCODE -ne 0) {
            return $true
        }
        $imageTime = [datetime]::Parse($created, $null, [System.Globalization.DateTimeStyles]::RoundtripKind)

        foreach ($rel in $WatchPaths) {
            $full = Join-Path $RepoRoot $rel
            if (-not (Test-Path $full)) {
                continue
            }
            $item = Get-Item $full
            if ($item.PSIsContainer) {
                $newest = Get-ChildItem -Path $full -Recurse -File -ErrorAction SilentlyContinue |
                    Sort-Object LastWriteTimeUtc -Descending |
                    Select-Object -First 1
                if ($newest -and $newest.LastWriteTimeUtc -gt $imageTime.ToUniversalTime()) {
                    return $true
                }
            } elseif ($item.LastWriteTimeUtc -gt $imageTime.ToUniversalTime()) {
                return $true
            }
        }
        return $false
    } finally {
        $ErrorActionPreference = $prev
    }
}
