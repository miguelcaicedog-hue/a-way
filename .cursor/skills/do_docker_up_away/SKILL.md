---
name: do_docker_up_away
description: >-
  Reconstruye e inicia a-way-core y a-way-web con Docker Compose usando el
  código actual del working tree, sin tocar postgres. Rebuild solo si el código
  o Dockerfiles cambiaron (o con -ForceBuild). En cada build incrementa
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

Opciones:
- Sin flags: **rebuild solo si** `a-way-core` / `a-way-web` (fuentes o Dockerfile) son más nuevos que la imagen; si no, reinicio rápido sin `--build`.
- `-ForceBuild`: siempre `docker compose up --build`.
- `-SkipBuild`: nunca rebuild (solo `up -d`).

2. Si hay rebuild, incrementa `BUILD_NUMBER` y lo pasa como build arg. La versión queda `yyyy.MM.dd.BUILD_NUMBER`.
3. Toma `APP_CIFRADO_LLAVE` del entorno (proceso, usuario o máquina). Si falta, se detiene. Docker Compose la inyecta en `a-way-core`.
4. Comprueba que `postgres` ya esté en marcha. Si no, se detiene sin levantarlo.
5. Si hay un Vite en el puerto 443 o una API local en el 8080, el script los detiene para no pelear con los contenedores.
6. Si el contenedor **ffmpeg** (`away-ffmpeg`) no está corriendo, lo levanta con Compose. Si ya corre, lo reutiliza.
7. Si **cloudflared** no está corriendo o el túnel no responde, lo recrea; solo reutiliza si responde. Exporta `TIKTOK_REDIRECT_URI` / CORS y guarda `.tiktok-tunnel-url`.
8. Asegura **cloudflared-guard**.
9. Ejecuta `docker compose up` (`--build` solo si hace falta) `-d --no-deps a-way-core a-way-web`, espera health con poll corto (~2s).
10. Confirma al usuario: pantalla https://away, API health, túnel/redirect, versión, y si el túnel cambió el Redirect URI en TikTok Developers.
11. No hagas commit ni push. No borres volúmenes ni bases. No toques `postgres`.
