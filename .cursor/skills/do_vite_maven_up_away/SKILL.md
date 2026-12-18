---
name: do_vite_maven_up_away
description: >-
  Levanta la API con Maven y la pantalla con Vite usando el código actual del
  working tree, sin tocar PostgreSQL. En cada arranque incrementa BUILD_NUMBER
  (versión yyyy.MM.dd.N). Úsala cuando el usuario pida do_vite_maven_up_away,
  levantar con Vite y Maven, desarrollo local, o cambios en caliente en front
  y API local.
---

# Levantar A-WAY con Vite y Maven

Arranca la API y la pantalla desde el código del disco. No levantes, detengas ni reconstruyas `postgres`. Asume que la base ya está disponible en `localhost:5432`.

1. Desde la raíz del repositorio, corre:

```powershell
powershell -File .cursor/skills/do_vite_maven_up_away/scripts/up.ps1
```

2. El script incrementa `BUILD_NUMBER` en el archivo `BUILD_NUMBER` de la raíz (no va a git). Maven lo recibe con `-Dbuild.number` y Vite con la variable de entorno `BUILD_NUMBER`. La versión queda `yyyy.MM.dd.BUILD_NUMBER`.
3. Toma `APP_CIFRADO_LLAVE` del entorno (proceso, usuario o máquina). Si falta, se detiene.
4. Detiene solo los contenedores `a-way-core` y `a-way-web` si están arriba, para liberar `8080` y `443`. No toca `postgres`.
5. Si ya hay Vite o una API local de Maven, los detiene y vuelve a arrancarlos con el código actual.
6. Si el contenedor **ffmpeg** (`away-ffmpeg`, imagen `lscr.io/linuxserver/ffmpeg`) no está corriendo, lo levanta con Compose. Si ya corre, lo reutiliza. La API local usa `docker exec` sobre el volumen compartido `a-way_away-volumns` (`APP_SECRETOS_DIR/tiktok-work` ↔ `/away-data/tiktok-work`).
7. Si el contenedor **cloudflared** (`away-cloudflared` en `docker-compose.yml`) no está corriendo, o está Up pero el túnel quick **no responde** (p. ej. `Tunnel not found` / DNS muerto), lo recrea (`cloudflare/cloudflared` → `http://host.docker.internal:8080`) y obtiene una URL nueva. Solo reutiliza si el túnel responde. Exporta `TIKTOK_REDIRECT_URI` y `APP_CORS_ALLOWED_ORIGINS`, y guarda la URL en `.tiktok-tunnel-url`. Requiere Docker Desktop (no hace falta instalar cloudflared ni ffmpeg en Windows).
8. Asegura **cloudflared-guard** para que, si el túnel caduca con Docker Desktop, se recree solo (y se reinicie `a-way-core` con el redirect nuevo cuando corre en Compose).
9. Espera a que `http://localhost:8080/api/health` responda `UP` y a que Vite quede listo.
10. Confirma al usuario:
   - Pantalla: https://away
   - API: http://localhost:8080/api/health
   - Túnel TikTok: URL pública + Redirect URI (`…/api/tiktok/oauth/callback`)
   - Versión: `yyyy.MM.dd.BUILD_NUMBER`
   - Si el túnel es nuevo o cambió, actualiza el Redirect URI en TikTok Developers.
11. No hagas commit ni push. No uses Docker para la API ni para la web en esta skill.
