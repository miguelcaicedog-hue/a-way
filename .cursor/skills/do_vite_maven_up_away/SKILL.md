---
name: do_vite_maven_up_away
description: >-
  Levanta la API con Maven y la pantalla con Vite usando el código actual del
  working tree, sin tocar PostgreSQL. Si Maven y Vite ya están sanos, los
  reutiliza (usa -ForceRestart para reiniciar). En reinicio incrementa
  BUILD_NUMBER (versión yyyy.MM.dd.N). Úsala cuando el usuario pida
  do_vite_maven_up_away, levantar con Vite y Maven, desarrollo local, o
  cambios en caliente en front y API local.
---

# Levantar A-WAY con Vite y Maven

Arranca la API y la pantalla desde el código del disco. No levantes, detengas ni reconstruyas `postgres`. Asume que la base ya está disponible en `localhost:5432`.

1. Desde la raíz del repositorio, corre:

```powershell
powershell -File .cursor/skills/do_vite_maven_up_away/scripts/up.ps1
```

Opciones:
- Sin flags: si la API ya responde UP y Vite está corriendo, **reutiliza** (solo asegura ffmpeg/túnel/guard).
- `-ForceRestart`: mata y vuelve a arrancar Maven + Vite.

2. Si reinicia, incrementa `BUILD_NUMBER` (`-Dbuild.number` / env Vite).
3. Toma `APP_CIFRADO_LLAVE` del entorno. Si falta, se detiene.
4. Al reiniciar: detiene contenedores `a-way-core` / `a-way-web` si ocupan puertos; no toca `postgres`.
5. Asegura **ffmpeg**, **cloudflared** (con health del túnel) y **cloudflared-guard**.
6. Espera health API con poll ~2s y Vite “ready”.
7. Confirma al usuario: pantalla, API, túnel/redirect, versión; si el túnel cambió, Redirect URI en TikTok Developers.
8. No hagas commit ni push. No uses Docker para la API ni para la web en esta skill.
