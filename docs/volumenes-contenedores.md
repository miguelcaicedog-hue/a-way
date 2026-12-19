# Volúmenes y directorios de los contenedores

Documentación de los volúmenes Docker de A-WAY, las rutas dentro de cada contenedor y para qué se usa cada directorio.

Compose está en `docker-compose.yml`. El nombre real del proyecto en Docker es `a-way`, así que un volumen declarado como `away-pg` aparece como `a-way_away-pg`.

## Resumen

| Volumen Compose | Nombre Docker | Tipo | Contenedores | Punto de montaje |
| --- | --- | --- | --- | --- |
| `away-pg` | `a-way_away-pg` | Volumen local de Docker | `postgres` | `/var/lib/postgresql/data` |
| `away-tablespace` | `a-way_away-tablespace` | Volumen local de Docker | `postgres` | `/var/lib/postgresql/tablespaces` |
| `away-volumns` | `a-way_away-volumns` | Volumen **externo** (bind a carpeta de Windows) | `a-way-core`, `a-way-web` (solo lectura), `ffmpeg` | `/away-data` |

`away-volumns` apunta a la carpeta del host:

`C:\Users\Usuario\a_way\VOLUMNS`

Montajes que **no** son volúmenes de datos (binds del host):

| Contenedor | Origen | Destino | Uso |
| --- | --- | --- | --- |
| `a-way-core` | `/var/run/docker.sock` | `/var/run/docker.sock` | `docker exec away-ffmpeg …` para estampar el logo |
| `cloudflared-guard` | `/var/run/docker.sock` | `/var/run/docker.sock` | Recrear el túnel si caduca |
| `cloudflared-guard` | raíz del repo `C:\Users\Usuario\Projects\a-way` | `/work` | Leer Compose y escribir `.tiktok-tunnel-url` |
| `cloudflared-guard` | `scripts/cloudflared-guard.sh` | `/guard.sh` | Script del vigilante (solo lectura) |

`cloudflared` no monta volúmenes: solo publica el túnel HTTPS hacia `http://host.docker.internal:8080`.

---

## 1. `away-pg` — datos de PostgreSQL

Directorio de datos del motor (`PGDATA`): catálogo, WAL, configuración interna y el enlace `pg_tblspc` hacia el tablespace.

| Dónde | Ruta |
| --- | --- |
| Dentro de `postgres` | `/var/lib/postgresql/data` |
| Volumen Docker | `a-way_away-pg` |
| Mountpoint en la VM de Docker Desktop | `/var/lib/docker/volumes/a-way_away-pg/_data` |
| Explorador de Windows | `\\wsl$\docker-desktop\mnt\docker-desktop-disk\data\docker\volumes\a-way_away-pg\_data` |

Subdirectorios típicos (los crea Postgres):

| Carpeta / archivo | Para qué |
| --- | --- |
| `base/` | Archivos de las bases del tablespace por defecto |
| `global/` | Catálogo global del clúster |
| `pg_wal/` | Write-ahead log |
| `pg_tblspc/` | Enlaces simbólicos a tablespaces (`ts_away`) |
| `pg_xact/`, `pg_multixact/`, `pg_subtrans/` | Estado de transacciones |
| `PG_VERSION`, `pg_hba.conf`, `pg_ident.conf` | Versión y autenticación |

No borres este volumen si quieres conservar la base. Recrear el contenedor `postgres` no lo elimina. Backup: [BACKUP.md](../BACKUP.md).

---

## 2. `away-tablespace` — tablespace `ts_away`

Las tablas e índices de la aplicación viven en el tablespace PostgreSQL `ts_away` (regla de base de datos del proyecto). Esa carpeta está en su propio volumen para que sobreviva si se recrea el contenedor.

| Dónde | Ruta |
| --- | --- |
| Dentro de `postgres` | `/var/lib/postgresql/tablespaces/ts_away` |
| Volumen Docker | `a-way_away-tablespace` |
| Enlace desde PGDATA | `/var/lib/postgresql/data/pg_tblspc/<oid>` → `/var/lib/postgresql/tablespaces/ts_away` |

Postgres crea el subdirectorio `ts_away` la primera vez que se define el tablespace. Sin esta carpeta se pierden los datos de negocio aunque `away-pg` siga ahí.

---

## 3. `away-volumns` → `/away-data` — secretos, certificados, videos y trabajo TikTok

Volumen **externo** (`external: true`, nombre fijo `a-way_away-volumns`). Es un bind a `C:\Users\Usuario\a_way\VOLUMNS`.

Quién lo monta:

| Contenedor | Modo | Por qué |
| --- | --- | --- |
| `a-way-core` | lectura/escritura | Secretos de BD, work dir ffmpeg, escaneo de videos |
| `a-way-web` | **solo lectura** (`ro`) | Certificado HTTPS de Nginx |
| `away-ffmpeg` | lectura/escritura | Lee el video de entrada y escribe el MP4 con logo en `/away-data/tiktok-work` |

En desarrollo con Maven (sin contenedor de API), la misma carpeta del host se usa como `APP_SECRETOS_DIR` por defecto (`C:/Users/Usuario/a_way/VOLUMNS`). Vite lee los certificados desde `C:\Users\Usuario\a_way\VOLUMNS\certs`.

### Árbol actual (host = contenedor)

```text
C:\Users\Usuario\a_way\VOLUMNS          /away-data
├── masterkey                           secretos cifrados de conexión
├── bd.properties                       nombre, usuario y clave de la BD (cifrados)
├── certs\
│   ├── away.pem                        certificado TLS de https://away
│   └── away-key.pem                    llave privada TLS
├── Videos\
│   └── por_pasar\                      videos a escanear (TikTok)
├── tiktok-work\                        temporales del watermark (un UUID por envío)
└── away-core\
    └── config\                         reservado / histórico; la API no lo usa hoy
```

En Windows `Videos` y `videos` son la misma carpeta. Dentro del contenedor Linux el nombre real es `Videos`. En A-WAY (Docker) la ruta de escaneo es:

`/away-data/Videos/por_pasar`

(el placeholder de la pantalla también acepta `/away-data/videos/por_pasar` en este bind de Docker Desktop).

### Detalle de cada entrada

| Ruta contenedor | Ruta host | Quién la usa | Para qué |
| --- | --- | --- | --- |
| `/away-data/masterkey` | `...\VOLUMNS\masterkey` | `a-way-core` | Archivo cifrado con `APP_CIFRADO_LLAVE`. Al descifrarlo se obtiene la clave maestra que abre `bd.properties`. **No** está en git. |
| `/away-data/bd.properties` | `...\VOLUMNS\bd.properties` | `a-way-core` | Nombre de la base, usuario y clave, cifrados con la clave maestra. La API arma el JDBC hacia `postgres:5432`. |
| `/away-data/certs/away.pem` | `...\VOLUMNS\certs\away.pem` | `a-way-web` (y Vite en local) | Certificado HTTPS. Nginx: `ssl_certificate`. |
| `/away-data/certs/away-key.pem` | `...\VOLUMNS\certs\away-key.pem` | `a-way-web` (y Vite en local) | Llave del certificado. Nginx: `ssl_certificate_key`. |
| `/away-data/Videos/por_pasar` | `...\VOLUMNS\Videos\por_pasar` | `a-way-core` | Carpeta típica donde se copian los MP4 **antes** de pulsar Escanear. La API lee la ruta **dentro del proceso** (en Docker no ve `C:\`). |
| `/away-data/tiktok-work` | `...\VOLUMNS\tiktok-work` | `a-way-core` + `away-ffmpeg` | Directorio temporal por cada envío: copia del video, logo de la liga y MP4 estampado (`*-away.mp4`). Se borra al terminar el job. En Compose: `TIKTOK_WORK_DIR` y `TIKTOK_CONTAINER_WORK_DIR`. |
| `/away-data/tiktok-work/<uuid>/` | `...\VOLUMNS\tiktok-work\<uuid>\` | ambos | Un trabajo: `logo.*`, `input-<nombre>`, salida estampada. |
| `/away-data/away-core/config` | `...\VOLUMNS\away-core\config` | — | Carpeta presente en el volumen; el código actual no la lee. |

`APP_CIFRADO_LLAVE` **no** se guarda en este volumen ni en el repositorio. Tiene que estar en el entorno de Windows. Sin esa llave la API no abre `masterkey` / `bd.properties`.

### Variables que apuntan a este volumen

| Variable | Valor en Docker | Uso |
| --- | --- | --- |
| `APP_SECRETOS_DIR` | `/away-data` | Raíz de `masterkey` y `bd.properties`; fallback del work dir TikTok |
| `TIKTOK_WORK_DIR` | `/away-data/tiktok-work` | Work dir que ve Java |
| `TIKTOK_CONTAINER_WORK_DIR` | `/away-data/tiktok-work` | Misma ruta dentro de `away-ffmpeg` (`docker exec`) |

---

## 4. Qué no va en un volumen

| Contenedor | Qué es efímero |
| --- | --- |
| `a-way-core` | WAR / Tomcat dentro de la imagen. Al recrear el contenedor se pierde solo la capa del contenedor, no `/away-data`. |
| `a-way-web` | Build estático de React y `nginx.conf` van en la imagen. Solo `/away-data` es persistente (certs). |
| `cloudflared` | URL del quick tunnel; cambia si se recrea el contenedor. |
| Imágenes Docker | Capas de `postgres:16`, Tomcat, Nginx, ffmpeg. |

Los logs de Tomcat/Nginx están en el sistema de archivos del contenedor, no en estos volúmenes.

---

## 5. Comprobar montajes

```powershell
docker volume inspect a-way_away-volumns a-way_away-pg a-way_away-tablespace

docker inspect a-way-a-way-core-1 --format "{{range .Mounts}}{{.Type}} {{.Source}} -> {{.Destination}}{{println}}{{end}}"
docker inspect a-way-a-way-web-1 --format "{{range .Mounts}}{{.Type}} {{.Source}} -> {{.Destination}}{{println}}{{end}}"
docker inspect a-way-postgres-1 --format "{{range .Mounts}}{{.Type}} {{.Source}} -> {{.Destination}}{{println}}{{end}}"
docker inspect away-ffmpeg --format "{{range .Mounts}}{{.Type}} {{.Source}} -> {{.Destination}}{{println}}{{end}}"

docker compose exec a-way-core ls -la /away-data
docker compose exec postgres ls /var/lib/postgresql/data
docker compose exec postgres ls /var/lib/postgresql/tablespaces
```

Listar la carpeta del host:

```powershell
Get-ChildItem -Force C:\Users\Usuario\a_way\VOLUMNS
```

Más detalle de rutas de Postgres y `ts_away`: [INSTRUCCIONES.md](../INSTRUCCIONES.md#rutas-del-proyecto-el-volumen-y-el-tablespace). Flujo de videos TikTok: [tiktok-developers-setup.md](tiktok-developers-setup.md).
