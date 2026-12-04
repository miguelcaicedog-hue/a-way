# Actualizar imágenes, contenedores y aplicación

Estas instrucciones se ejecutan desde la raíz del repositorio, donde está `docker-compose.yml`. Hace falta Docker Desktop en ejecución.

La aplicación son tres contenedores:

| Servicio | Qué es | Dirección |
| --- | --- | --- |
| `postgres` | Base de datos PostgreSQL 16 | `localhost:5432` |
| `a-way-core` | API Java | http://localhost:8080/api/health |
| `a-way-web` | Pantalla web | http://localhost |

## 1. Actualizar las imágenes

Reconstruye las imágenes de la API y del front con el código actual:

```powershell
docker compose build
```

Para reconstruir solo una pieza:

```powershell
docker compose build a-way-core
docker compose build a-way-web
```

## 2. Levantar los contenedores

Sube la base, la API y el front. `--build` vuelve a construir las imágenes antes de arrancar, así que este comando también cubre el paso anterior:

```powershell
docker compose up --build -d
```

`-d` los deja corriendo en segundo plano. Sin `-d`, los registros quedan en la terminal y se detienen al cerrarla.

Comprobar que los tres están en marcha:

```powershell
docker compose ps
```

## 3. Abrir la aplicación

- Pantalla: http://localhost
- Estado de la API: http://localhost:8080/api/health

La API debe responder `UP`. La base se crea sola la primera vez y conserva los datos en el volumen `away-pg`.

Para copiar la base y volver a cargarla, sigue [BACKUP.md](BACKUP.md).

## Rutas del proyecto, el volumen y el tablespace

Estos comandos se ejecutan en PowerShell. El contenedor `postgres` tiene que estar en marcha para entrar a las carpetas de dentro.

### Proyecto

La raíz del repositorio, donde está `docker-compose.yml`:

`C:\Users\Usuario\Projects\a-way`

```powershell
cd C:\Users\Usuario\Projects\a-way
```

### Volumen `away-pg`

Docker Compose declara el volumen como `away-pg`. El nombre real en Docker es `a-way_away-pg`. Ahí vive el directorio de datos de PostgreSQL (`PGDATA`).

| Dónde | Ruta |
| --- | --- |
| Dentro del contenedor | `/var/lib/postgresql/data` |
| En la VM de Docker Desktop | `/mnt/docker-desktop-disk/data/docker/volumes/a-way_away-pg/_data` |
| Desde el Explorador de Windows | `\\wsl$\docker-desktop\mnt\docker-desktop-disk\data\docker\volumes\a-way_away-pg\_data` |

Ver el volumen y su punto de montaje:

```powershell
docker volume inspect a-way_away-pg
```

Entrar al directorio de datos desde el contenedor:

```powershell
docker compose exec postgres bash
cd /var/lib/postgresql/data
```

Listarlo sin abrir una sesión:

```powershell
docker compose exec postgres ls /var/lib/postgresql/data
```

Abrirlo desde Windows:

```powershell
cd \\wsl$\docker-desktop\mnt\docker-desktop-disk\data\docker\volumes\a-way_away-pg\_data
```

La misma carpeta desde la distro WSL `docker-desktop`:

```powershell
wsl -d docker-desktop -- ls /mnt/docker-desktop-disk/data/docker/volumes/a-way_away-pg/_data
```

### Tablespace `ts_away`

Las tablas y los índices de la aplicación están en el tablespace `ts_away`. Dentro del contenedor su carpeta es:

`/var/lib/postgresql/tablespaces/ts_away`

Esa carpeta vive en el sistema de archivos del contenedor, aparte del volumen `away-pg`. El enlace que PostgreSQL guarda en el directorio de datos apunta hacia ella:

`/var/lib/postgresql/data/pg_tblspc/<oid>` → `/var/lib/postgresql/tablespaces/ts_away`

Consultar la ruta que tiene registrada la base:

```powershell
docker compose exec -T postgres psql -U away -d away -c "SELECT spcname, pg_tablespace_location(oid) FROM pg_tablespace WHERE spcname = 'ts_away';"
```

Ver el enlace y entrar a la carpeta:

```powershell
docker compose exec postgres ls -l /var/lib/postgresql/data/pg_tblspc
docker compose exec postgres bash
cd /var/lib/postgresql/tablespaces/ts_away
```

Listarla sin abrir una sesión:

```powershell
docker compose exec postgres ls /var/lib/postgresql/tablespaces/ts_away
```

## Skills

Las skills viven en `.cursor/skills/`. En el chat se invocan con `/nombre`.

| Skill | Qué hace | Cómo usarla |
| --- | --- | --- |
| `do_backup_away` | Copia lógica de la base `away` en `backups/away-AAAA-MM-DD-HHmm.dump` | En el chat: `/do_backup_away` |

También se puede ejecutar desde la raíz del repositorio:

```powershell
powershell -File .cursor/skills/do_backup_away/scripts/backup.ps1
```

El script levanta solo el contenedor `postgres` si está detenido. No restaura la base ni borra volcados anteriores. La carpeta `backups/` no se sube a git. Para recuperar un volcado, sigue [BACKUP.md](BACKUP.md).

## Detener y volver a cargar

Detiene los contenedores sin borrar la base:

```powershell
docker compose stop
```

Vuelve a levantarlos con las imágenes que ya están construidas:

```powershell
docker compose start
```

Después de un cambio de código, hay que reconstruir y recrear los contenedores:

```powershell
docker compose up --build -d
```
