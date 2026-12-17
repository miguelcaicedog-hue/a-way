# A-WAY

Plataforma para la administración de campeonatos. `a-way-web` es el front en React. `a-way-core` es la API Java 11 empaquetada como WAR y servida por Tomcat 9. PostgreSQL guarda los datos.

## Servicios (Docker Compose)

| Servicio | Rol |
| --- | --- |
| `postgres` | Base de datos |
| `a-way-core` | API (incluye `ffmpeg` en la imagen para estampar logos en videos) |
| `a-way-web` | Front (Nginx) |
| `cloudflared` | Túnel HTTPS para OAuth de TikTok (`away-cloudflared` → puerto `8080` del host) |

## Arranque

Desde la raíz del repositorio (o con las skills `/do_docker_up_away` / `/do_vite_maven_up_away`; ver [INSTRUCCIONES.md](INSTRUCCIONES.md)):

```bash
docker compose up --build
```

- Pantalla: https://away
- API: http://localhost:8080/api/health

Los ups de Cursor levantan `cloudflared` si no está corriendo y reutilizan el túnel si ya está arriba.

## TikTok (borradores)

Módulo para escanear videos locales, estampar el logo de la liga y subirlos a borradores de TikTok. Guía completa:

- [docs/tiktok-developers-setup.md](docs/tiktok-developers-setup.md)
- Variables de ejemplo: [.env.example](.env.example)

## Variables

La conexión a la base no se escribe en este archivo. La API la lee del entorno o de `bd.properties`. `APP_CIFRADO_LLAVE` también llega solo por el entorno.

| Variable | Uso |
| --- | --- |
| `APP_CORS_ALLOWED_ORIGINS` | Orígenes permitidos para `/api` (los ups añaden la URL del túnel) |
| `VITE_API_BASE_URL` | Prefijo de la API en el front. Vacío: las llamadas van a `/api` |
| `TIKTOK_CLIENT_KEY` / `TIKTOK_CLIENT_SECRET` | App en TikTok Developers |
| `TIKTOK_REDIRECT_URI` | Callback OAuth; lo rellenan los scripts de up con la URL de `cloudflared` |
| `FFMPEG_PATH` | Solo desarrollo Maven/Vite en Windows. En Docker el default `ffmpeg` basta |
