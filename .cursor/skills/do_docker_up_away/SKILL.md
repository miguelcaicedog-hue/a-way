---
name: do_docker_up_away
description: >-
  Reconstruye e inicia a-way-core y a-way-web con Docker Compose usando el
  código actual del working tree, sin tocar postgres. En cada build incrementa
  BUILD_NUMBER (versión yyyy.MM.dd.N). Úsala cuando el usuario pida
  do_docker_up_away, levantar API y web con Docker, o aplicar los últimos
  cambios en contenedores.
---

# Levantar A-WAY con Docker

Reconstruye las imágenes de API y web con el código del disco e inicia solo esos contenedores. No levantes, detengas ni reconstruyas `postgres`. No uses Vite ni Maven local para esta skill.

1. Desde la raíz del repositorio, corre:

```powershell
powershell -File .cursor/skills/do_docker_up_away/scripts/up.ps1
```

2. El script incrementa `BUILD_NUMBER` en el archivo `BUILD_NUMBER` de la raíz (no va a git) y lo pasa a Docker Compose como build arg. La versión queda `yyyy.MM.dd.BUILD_NUMBER` en API y web.
3. Toma `APP_CIFRADO_LLAVE` del entorno (proceso, usuario o máquina). Si falta, se detiene. Docker Compose la inyecta en `a-way-core`.
4. Comprueba que `postgres` ya esté en marcha. Si no, se detiene sin levantarlo.
5. Si hay un Vite en el puerto 443 o una API local en el 8080, el script los detiene para no pelear con los contenedores.
6. Si el contenedor **ffmpeg** (`away-ffmpeg`, imagen `lscr.io/linuxserver/ffmpeg`) no está corriendo, lo levanta con Compose. Si ya corre, lo reutiliza (no lo recrea).
7. Si el contenedor **cloudflared** (`away-cloudflared`) no está corriendo, o está Up pero el túnel quick **no responde** (p. ej. `Tunnel not found` / DNS muerto), lo recrea con Compose y obtiene una URL nueva. Solo reutiliza si el túnel responde. Exporta `TIKTOK_REDIRECT_URI` / `APP_CORS_ALLOWED_ORIGINS` (inyectados a `a-way-core`) y guarda la URL en `.tiktok-tunnel-url`.
8. Asegura **cloudflared-guard** (`away-cloudflared-guard`): vigila el túnel en Compose/Docker Desktop y lo recrea si caduca (también reinicia `a-way-core` con el redirect nuevo).
9. Ejecuta `docker compose up --build -d --no-deps a-way-core a-way-web` (no detiene `ffmpeg`, `cloudflared`, `cloudflared-guard` ni `postgres`), espera a que `http://localhost:8080/api/health` responda `UP` e informa las URLs y la versión.
10. Confirma al usuario:
   - Pantalla: https://away
   - API: http://localhost:8080/api/health
   - Túnel TikTok: URL pública + Redirect URI (`…/api/tiktok/oauth/callback`)
   - Versión: `yyyy.MM.dd.BUILD_NUMBER`
   - Si el túnel es nuevo o cambió, actualiza el Redirect URI en TikTok Developers.
11. No hagas commit ni push. No borres volúmenes ni bases. No toques `postgres`.
