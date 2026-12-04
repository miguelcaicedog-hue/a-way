$ErrorActionPreference = 'Stop'
Set-Location (Resolve-Path (Join-Path $PSScriptRoot '..\..\..\..'))

if (-not (Test-Path 'docker-compose.yml')) {
    throw 'No está docker-compose.yml. Ejecuta el backup desde la raíz del repositorio a-way.'
}

$enMarcha = docker compose ps --status running --services
if ($LASTEXITCODE -ne 0) {
    throw 'Docker Compose no respondió. Comprueba que Docker Desktop esté en ejecución.'
}
if ($enMarcha -notcontains 'postgres') {
    docker compose up -d postgres
    if ($LASTEXITCODE -ne 0) {
        throw 'No se pudo levantar el contenedor postgres.'
    }
    docker compose exec -T postgres pg_isready -U away -d away
    if ($LASTEXITCODE -ne 0) {
        throw 'Postgres no aceptó conexiones a tiempo.'
    }
}

New-Item -ItemType Directory -Force -Path 'backups' | Out-Null
$nombre = 'away-{0:yyyy-MM-dd-HHmm}.dump' -f (Get-Date)
$destino = Join-Path 'backups' $nombre

docker compose exec -T postgres pg_dump -U away -d away -Fc -f /tmp/away.dump
if ($LASTEXITCODE -ne 0) {
    throw 'pg_dump falló. No se creó el backup.'
}
docker compose cp postgres:/tmp/away.dump $destino
if ($LASTEXITCODE -ne 0) {
    throw 'No se pudo copiar el volcado fuera del contenedor.'
}

$archivo = Get-Item $destino
if ($archivo.Length -le 0) {
    throw "El archivo $($archivo.FullName) quedó vacío."
}

Write-Output $archivo.FullName
Write-Output $archivo.Length
