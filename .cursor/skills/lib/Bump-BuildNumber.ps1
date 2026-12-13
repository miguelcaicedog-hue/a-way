function Bump-BuildNumber {
    param(
        [Parameter(Mandatory = $true)]
        [string]$RepoRoot
    )

    $archivo = Join-Path $RepoRoot 'BUILD_NUMBER'
    $actual = 0
    if (Test-Path $archivo) {
        $texto = (Get-Content -Path $archivo -Raw -ErrorAction SilentlyContinue)
        if ($null -ne $texto -and $texto.Trim() -match '^\d+$') {
            $actual = [int]$texto.Trim()
        }
    }

    $siguiente = $actual + 1
    Set-Content -Path $archivo -Value $siguiente -NoNewline -Encoding ascii
    $env:BUILD_NUMBER = [string]$siguiente

    $fecha = Get-Date -Format 'yyyy.MM.dd'
    Write-Host "BUILD_NUMBER=$siguiente"
    Write-Host "version=$fecha.$siguiente"
    return $siguiente
}
