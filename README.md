# A-WAY

Plataforma para la administración de campeonatos. `a-way-web` es el front en React. `a-way-core` es la API Java 11 empaquetada como WAR y servida por Tomcat 9. PostgreSQL guarda los datos.

## Servicios (Docker Compose)

| Servicio | Rol |
| --- | --- |
| `postgres` | Base de datos |
| `a-way-core` | API (usa `docker exec` hacia `away-ffmpeg` para estampar logos) |
| `a-way-web` | Front (Nginx) |
| `ffmpeg` | Contenedor idle `away-ffmpeg` (`lscr.io/linuxserver/ffmpeg`) para watermark TikTok |
| `cloudflared` | Túnel HTTPS para OAuth de TikTok (`away-cloudflared` → puerto `8080` del host) |
| `cloudflared-guard` | Vigila el quick tunnel; si caduca lo recrea y reinicia `a-way-core` con el redirect nuevo |

## Arranque

Desde la raíz del repositorio (o con las skills `/do_docker_up_away` / `/do_vite_maven_up_away`; ver [INSTRUCCIONES.md](INSTRUCCIONES.md)):

```bash
docker compose up --build
```

- Pantalla: https://away
- API: http://localhost:8080/api/health

`docker compose up -d` levanta `ffmpeg`, `cloudflared` y `cloudflared-guard`. Para validar o recuperar el túnel sin Cursor: `powershell -File scripts/tiktok-tunel.ps1`. Guía: [docs/tiktok-developers-setup.md](docs/tiktok-developers-setup.md).

Volúmenes Docker, rutas en contenedor/host y uso de cada directorio: [docs/volumenes-contenedores.md](docs/volumenes-contenedores.md).

## TikTok (borradores)

Módulo para escanear videos locales, estampar el logo de la liga y subirlos a borradores de TikTok. Guía completa:

- [docs/tiktok-developers-setup.md](docs/tiktok-developers-setup.md)
- Variables de ejemplo: [.env.example](.env.example)

## Variables

La conexión a la base no se escribe en este archivo. La API la lee del entorno o de `bd.properties`. `APP_CIFRADO_LLAVE` también llega solo por el entorno.

| Variable | Uso |
| --- | --- |
| `APP_CORS_ALLOWED_ORIGINS` | Orígenes permitidos para `/api` (`scripts/tiktok-tunel.ps1` y el guard añaden la URL del túnel) |
| `VITE_API_BASE_URL` | Prefijo de la API en el front. Vacío: las llamadas van a `/api` |
| `TIKTOK_CLIENT_KEY` / `TIKTOK_CLIENT_SECRET` | App en TikTok Developers |
| `TIKTOK_REDIRECT_URI` | Callback OAuth; `scripts/tiktok-tunel.ps1` y el guard lo rellenan con la URL de `cloudflared` |
| `TIKTOK_FFMPEG_CONTAINER` | Contenedor ffmpeg (`away-ffmpeg` por defecto) |
| `TIKTOK_WORK_DIR` | Work dir Java; en Docker `/away-data/tiktok-work` (vacío en Maven = `APP_SECRETOS_DIR/tiktok-work`) |
| `SPRING_MAIL_HOST` / `SPRING_MAIL_PORT` | SMTP de Gmail (`smtp.gmail.com`, `587`) |
| `SPRING_MAIL_USERNAME` / `SPRING_MAIL_PASSWORD` | Cuenta Gmail y clave de aplicación |
| `APP_MAIL_FROM` | Remitente; la misma cuenta Gmail |
