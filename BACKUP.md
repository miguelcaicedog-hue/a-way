# Backup y restauración de la base

Estos comandos se ejecutan en PowerShell desde la raíz del repositorio, con Docker Desktop en marcha y el contenedor `postgres` levantado. La base es `away` y el usuario es `away`.

El volcado es una copia lógica: esquema, datos e historial de Flyway. Las tablas y los índices de la aplicación están en el tablespace `ts_away`. El archivo lo nombra, pero no crea el tablespace ni guarda su carpeta. En este Postgres `ts_away` ya existe.

Si se pierde esa carpeta, se pierden los datos que había dentro. Un volcado tomado antes permite volver a crear las tablas al restaurar, siempre que exista de nuevo un tablespace vacío llamado `ts_away`. Sin un volcado anterior, esos datos no se recuperan.

Los archivos quedan en `backups/` y no se suben a git.

## Sacar el backup

Crea la carpeta y genera el volcado dentro del contenedor. No redirijas la salida de `pg_dump` con `>`: PowerShell puede alterar el archivo binario.

```powershell
New-Item -ItemType Directory -Force backups
docker compose exec -T postgres pg_dump -U away -d away -Fc -f /tmp/away.dump
docker compose cp postgres:/tmp/away.dump .\backups\away-AAAA-MM-DD.dump
```

Sustituye `AAAA-MM-DD` por la fecha del día. El contenedor `postgres` tiene que estar en marcha.

## Restaurar el backup

La restauración reemplaza los datos actuales de `away`. `ts_away` tiene que existir antes de empezar.

Detén la API y la pantalla para que nadie escriba durante la carga:

```powershell
docker compose stop a-way-core a-way-web
```

Copia el archivo al contenedor y cárgalo. Cambia el nombre por el del volcado que quieras recuperar:

```powershell
docker compose cp .\backups\away-AAAA-MM-DD.dump postgres:/tmp/away.dump
docker compose exec -T postgres pg_restore -U away -d away --clean --if-exists --no-owner /tmp/away.dump
```

Vuelve a iniciar la API y la pantalla, y comprueba que la API responde `UP`:

```powershell
docker compose start a-way-core a-way-web
```

- API: http://localhost:8080/api/health
- Pantalla: http://localhost
