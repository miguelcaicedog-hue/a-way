---
name: do_vite_maven_up_away
description: >-
  Levanta la API con Maven y la pantalla con Vite usando el código actual del
  working tree, sin tocar PostgreSQL. Úsala cuando el usuario pida
  do_vite_maven_up_away, levantar con Vite y Maven, desarrollo local, o
  cambios en caliente en front y API local.
---

# Levantar A-WAY con Vite y Maven

Arranca la API y la pantalla desde el código del disco. No levantes, detengas ni reconstruyas `postgres`. Asume que la base ya está disponible en `localhost:5432`.

1. Desde la raíz del repositorio, corre:

```powershell
powershell -File .cursor/skills/do_vite_maven_up_away/scripts/up.ps1
```

2. El script toma `APP_CIFRADO_LLAVE` del entorno (proceso, usuario o máquina). Si falta, se detiene.
3. Detiene solo los contenedores `a-way-core` y `a-way-web` si están arriba, para liberar `8080` y `443`. No toca `postgres`.
4. Si ya hay Vite o una API local de Maven, los detiene y vuelve a arrancarlos con el código actual.
5. Espera a que `http://localhost:8080/api/health` responda `UP` y a que Vite quede listo.
6. Confirma al usuario:
   - Pantalla: https://away
   - API: http://localhost:8080/api/health
7. No hagas commit ni push. No uses Docker para la API ni para la web en esta skill.
