---
name: do_docker_up_away
description: >-
  Reconstruye e inicia postgres, a-way-core y a-way-web con Docker Compose
  usando el código actual del working tree. Úsala cuando el usuario pida
  do_docker_up_away, levantar con Docker, subir API y web con Docker, o
  aplicar los últimos cambios en contenedores.
---

# Levantar A-WAY con Docker

Reconstruye las imágenes con el código que hay ahora en el disco e inicia los tres servicios. No uses Vite ni Maven local para esta skill.

1. Desde la raíz del repositorio, corre:

```powershell
powershell -File .cursor/skills/do_docker_up_away/scripts/up.ps1
```

2. El script toma `APP_CIFRADO_LLAVE` del entorno (proceso, usuario o máquina). Si falta, se detiene. Docker Compose la inyecta en `a-way-core`.
3. Si hay un Vite en el puerto 443 o una API local en el 8080, el script los detiene para no pelear con los contenedores.
4. Ejecuta `docker compose up --build -d`, espera a que `http://localhost:8080/api/health` responda `UP` e informa las URLs.
5. Confirma al usuario:
   - Pantalla: https://away
   - API: http://localhost:8080/api/health
6. No hagas commit ni push. No borres volúmenes ni bases.
