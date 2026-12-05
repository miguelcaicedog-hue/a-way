# A-WAY

Plataforma vacía para la administración de campeonatos. `a-way-web` es el front en React. `a-way-core` es la API Java 11 empaquetada como WAR y servida por Tomcat 9. PostgreSQL guarda los datos. Las tres piezas se levantan con Docker Compose.

## Arranque

Desde la raíz del repositorio:

```bash
docker compose up --build
```

- Front: http://localhost
- API: http://localhost:8080/api/health

La pantalla del front muestra el mismo estado de la API y de la base.

## Variables

La conexión a la base no se escribe en este archivo. La API la lee del entorno o de `bd.properties`. `APP_CIFRADO_LLAVE` también llega solo por el entorno.

| Variable | Uso |
| --- | --- |
| `APP_CORS_ALLOWED_ORIGINS` | Origen permitido para `/api` |
| `VITE_API_BASE_URL` | Prefijo de la API en el front. Vacío: las llamadas van a `/api` |
