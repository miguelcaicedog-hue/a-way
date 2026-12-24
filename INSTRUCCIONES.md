# A-WAY

Comandos desde la raíz del repositorio, donde está `docker-compose.yml`.

| Pieza | Qué es | Dirección |
| --- | --- | --- |
| `postgres` | Base PostgreSQL 16 | `localhost:5432` |
| `a-way-core` | API Java | http://localhost:8080/api/health |
| Pantalla | Nginx en Docker, o Vite en desarrollo | https://away |

El nombre `away` apunta a esta máquina en `C:\Windows\System32\drivers\etc\hosts`:

```
127.0.0.1 away
::1 away
```

La API debe responder `UP`. La base se crea sola la primera vez y conserva los datos en el volumen `away-pg`. Para copiarla o restaurarla, sigue [BACKUP.md](BACKUP.md).

La conexión de la API sale de `C:\Users\Usuario\a_way\VOLUMNS` (`masterkey` y `bd.properties`). En Docker esa carpeta es el volumen `a-way_away-volumns`, montado en `a-way-core` como `/away-data`. Antes de levantar la API tiene que existir la variable de entorno `APP_CIFRADO_LLAVE`. Su valor no se guarda en el repositorio ni en esa carpeta. Tiene que ser la misma llave con la que se cifraron esos archivos. Otra llave no los abre.

En PowerShell, para la ventana donde vas a arrancar la API:

```powershell
$env:APP_CIFRADO_LLAVE = '<tu-llave>'
```

Eso dura solo mientras esa ventana siga abierta. Para dejarla en tu usuario de Windows y que la vean las ventanas nuevas:

```powershell
[System.Environment]::SetEnvironmentVariable('APP_CIFRADO_LLAVE', '<tu-llave>', 'User')
```

Cierra y vuelve a abrir PowerShell después de ese comando.

Docker no trae el valor dentro de `docker-compose.yml`. Lo copia de la variable de esa ventana. Defínela antes de levantar el contenedor:

```powershell
$env:APP_CIFRADO_LLAVE = '<tu-llave>'
docker compose up -d a-way-core
```

La API que ya está corriendo la tiene cargada. Hay que volver a definirla al abrir otra terminal o al reiniciar el contenedor.

Hay dos formas de abrir la pantalla. Las dos usan el puerto 443, así que solo una puede estar activa. El certificado y la llave están en `C:\Users\Usuario\a_way\VOLUMNS\certs`. Docker lee esa carpeta por el volumen `a-way_away-volumns`, montado en el contenedor web como `/away-data`. El puerto 80 redirige a HTTPS.

## Levantar con Docker

Hace falta Docker Desktop. Los servicios (postgres, API, web, ffmpeg, cloudflared, cloudflared-guard) quedan en contenedores. Nginx sirve el front ya construido y reenvía `/api/` a la API.

Reconstruir las imágenes y levantar todo:

```powershell
docker compose up --build -d
```

Reconstruir solo una pieza:

```powershell
docker compose build a-way-core
docker compose build a-way-web
```

Comprobar que están en marcha:

```powershell
docker compose ps
```

- Pantalla: https://away
- API: http://localhost:8080/api/health

El túnel de TikTok no depende de Cursor. Con Docker Desktop, desde la raíz del repositorio:

```powershell
powershell -File scripts/tiktok-tunel.ps1 -SoloValidar
powershell -File scripts/tiktok-tunel.ps1
```

El primero valida. El segundo levanta o recrea el túnel si no responde, y alinea `TIKTOK_REDIRECT_URI` de la API. Detalle: parte B de [docs/tiktok-developers-setup.md](docs/tiktok-developers-setup.md).

Detener los contenedores sin borrar la base:

```powershell
docker compose stop
```

Volver a levantarlos con las imágenes que ya están construidas:

```powershell
docker compose start
```

Después de un cambio de código, hay que reconstruir:

```powershell
docker compose up --build -d
```

## Levantar con Vite

Vite sirve el front en caliente, también en el puerto 443, con el certificado de `C:\Users\Usuario\a_way\VOLUMNS\certs`. La base sigue en Docker. La API puede ser el contenedor `a-way-core` o un proceso local de Maven. Vite reenvía `/api` a `http://localhost:8080`.

El puerto 443 en Windows a veces pide PowerShell como administrador. Si el contenedor web está arriba, libéralo antes:

```powershell
docker compose stop a-way-web
```

1. Base de datos:

```powershell
docker compose up -d postgres
```

2. API. Elige una de las dos.

Contenedor:

```powershell
docker compose up -d a-way-core
```

O Maven, desde `a-way-core` (Java 11). Usa la base de `localhost:5432`. En esa misma ventana de PowerShell carga antes `APP_CIFRADO_LLAVE`. El proceso de Maven solo ve las variables de esa ventana. Si no está, la API no arranca: falta la llave para abrir `masterkey` y `bd.properties`.

```powershell
$env:APP_CIFRADO_LLAVE = '<tu-llave>'
cd a-way-core
mvn -DskipTests spring-boot:run
```

Si ya la dejaste en el usuario de Windows, abre una ventana nueva y el valor llega solo. Una ventana que ya estaba abierta no lo ve.

3. Front, en otra terminal, desde `a-way-web`. La primera vez instala las dependencias:

```powershell
cd a-way-web
npm install
npm run dev
```

- Pantalla: https://away
- API: http://localhost:8080/api/health

`npm run dev` se queda en esa terminal. Ciérrala para detener Vite.

## Skills

Las skills viven en `.cursor/skills/`. En el chat se invocan con `/nombre`.

| Skill | Qué hace | Cómo usarla |
| --- | --- | --- |
| `do_backup_away` | Copia lógica de la base `away` en `backups/away-AAAA-MM-DD-HHmm.dump` | En el chat: `/do_backup_away` |
| `do_docker_up_away` | Reconstruye e inicia API y web con Docker; asegura `ffmpeg`, `cloudflared` y `cloudflared-guard` (TikTok); no toca postgres | En el chat: `/do_docker_up_away` |
| `do_vite_maven_up_away` | Levanta API con Maven y pantalla con Vite; asegura `ffmpeg`, `cloudflared` y `cloudflared-guard` (TikTok, vía Docker); no toca postgres | En el chat: `/do_vite_maven_up_away` |

También desde la raíz del repositorio:

```powershell
powershell -File .cursor/skills/do_backup_away/scripts/backup.ps1
powershell -File .cursor/skills/do_docker_up_away/scripts/up.ps1
powershell -File .cursor/skills/do_vite_maven_up_away/scripts/up.ps1
```

`do_backup_away` levanta solo el contenedor `postgres` si está detenido. No restaura la base ni borra volcados anteriores. La carpeta `backups/` no se sube a git. Para recuperar un volcado, sigue [BACKUP.md](BACKUP.md).

`do_docker_up_away` necesita `APP_CIFRADO_LLAVE`, libera 443/8080 si Vite/Maven local los ocupan, y no toca `postgres`. Asegura **`ffmpeg`**, **`cloudflared`** (con health del túnel) y **`cloudflared-guard`**. Solo hace `--build` si el código/Dockerfiles son más nuevos que las imágenes (o con `-ForceBuild`); si no, reinicio rápido. Poll de health ~2s. En rebuild incrementa `BUILD_NUMBER`.

`do_vite_maven_up_away` necesita `APP_CIFRADO_LLAVE` y Docker Desktop (ffmpeg/túnel/guard). Si Maven+Vite ya están sanos, **reutiliza** (usa `-ForceRestart` para reiniciar). Si reinicia, libera contenedores core/web, arranca Maven+Vite en paralelo e incrementa `BUILD_NUMBER`.

El contador vive en el archivo `BUILD_NUMBER` de la raíz del repo (ignorado por git). Docker Compose pasa el valor como build arg a `a-way-core` y `a-way-web`.

Configuración de la app TikTok, OAuth y flujo de videos: [docs/tiktok-developers-setup.md](docs/tiktok-developers-setup.md).

Inventario de volúmenes de todos los contenedores: [docs/volumenes-contenedores.md](docs/volumenes-contenedores.md).

## Rutas del proyecto, el volumen y el tablespace

El contenedor `postgres` tiene que estar en marcha para entrar a las carpetas de dentro.

### Proyecto

La raíz del repositorio:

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

Esa carpeta está en el volumen Docker `away-tablespace`, no en la capa del contenedor. Así sobrevive si el contenedor se recrea. El enlace que PostgreSQL guarda en el directorio de datos apunta hacia ella:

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
