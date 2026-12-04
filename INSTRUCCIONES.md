# Actualizar imágenes, contenedores y aplicación

Estas instrucciones se ejecutan desde la raíz del repositorio, donde está `docker-compose.yml`. Hace falta Docker Desktop en ejecución.

La aplicación son tres contenedores:

| Servicio | Qué es | Dirección |
| --- | --- | --- |
| `postgres` | Base de datos PostgreSQL 16 | `localhost:5432` |
| `a-way-core` | API Java | http://localhost:8080/api/health |
| `a-way-web` | Pantalla web | http://localhost |

## 1. Actualizar las imágenes

Reconstruye las imágenes de la API y del front con el código actual:

```powershell
docker compose build
```

Para reconstruir solo una pieza:

```powershell
docker compose build a-way-core
docker compose build a-way-web
```

## 2. Levantar los contenedores

Sube la base, la API y el front. `--build` vuelve a construir las imágenes antes de arrancar, así que este comando también cubre el paso anterior:

```powershell
docker compose up --build -d
```

`-d` los deja corriendo en segundo plano. Sin `-d`, los registros quedan en la terminal y se detienen al cerrarla.

Comprobar que los tres están en marcha:

```powershell
docker compose ps
```

## 3. Abrir la aplicación

- Pantalla: http://localhost
- Estado de la API: http://localhost:8080/api/health

La API debe responder `UP`. La base se crea sola la primera vez y conserva los datos en el volumen `away-pg`.

Para copiar la base y volver a cargarla, sigue [BACKUP.md](BACKUP.md).

## Detener y volver a cargar

Detiene los contenedores sin borrar la base:

```powershell
docker compose stop
```

Vuelve a levantarlos con las imágenes que ya están construidas:

```powershell
docker compose start
```

Después de un cambio de código, hay que reconstruir y recrear los contenedores:

```powershell
docker compose up --build -d
```
