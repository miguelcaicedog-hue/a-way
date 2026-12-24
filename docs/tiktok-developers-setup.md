# Guía paso a paso: TikTok + A-WAY (local)

Esta guía es para subir videos a **borradores** de TikTok desde A-WAY (que corre solo en tu PC), y luego ponerles música de **Favoritos** en la app TikTok.

## Antes de empezar: qué problema resuelve el túnel

- A-WAY vive en tu computadora (`https://away` / `localhost:8080`).
- TikTok, al autorizar la app, **redirige el navegador** a una URL que debe ser **pública** (`https://…` en internet).
- `localhost` y `https://away` **no existen en internet**, así que TikTok no puede llegar a ellos.
- **cloudflared** crea un puente: una URL pública temporal → tu API en el puerto 8080.

```text
TikTok  →  https://xxxx.trycloudflare.com/api/tiktok/oauth/callback
                │
                ▼  (túnel)
         http://localhost:8080  (a-way-core)
```

---

## Parte A — Una sola vez (instalación)

Haz esto la primera vez. No lo repitas cada día salvo que cambies de PC o de app TikTok.

### A1. Instalar herramientas

1. **ffmpeg** (estampa el logo de la liga en el video) — **contenedor Docker** del proyecto
   - No hace falta instalar ffmpeg en Windows.
   - Imagen `lscr.io/linuxserver/ffmpeg`, contenedor `away-ffmpeg` (definido en `docker-compose.yml`).
   - Queda idle (`sleep infinity`); la API invoca `docker exec away-ffmpeg ffmpeg …` sobre el volumen `a-way_away-volumns` montado en `/away-data` (work dir: `/away-data/tiktok-work`).
   - `docker compose up -d ffmpeg` lo **levanta si no está corriendo**; si ya corre, **lo reutiliza**.
   - Requisito: **Docker Desktop** en marcha (también con Maven local).

2. **cloudflared** (túnel HTTPS) — **contenedor Docker** del proyecto
   - No hace falta instalar cloudflared en Windows.
   - Está definido en `docker-compose.yml` (imagen `cloudflare/cloudflared`, contenedor `away-cloudflared`).
   - Apunta a `http://host.docker.internal:8080` (API publicada en el puerto 8080 del PC, ya sea Docker o Maven).
   - `docker compose up -d cloudflared cloudflared-guard` lo **levanta si no está corriendo**.
   - Servicio Compose **`cloudflared-guard`**: si el túnel caduca, lo recrea solo, escribe `.tiktok-tunnel-url` y reinicia `a-way-core` con el redirect nuevo (sigue haciendo falta pegar el Redirect URI en TikTok Developers si cambió).
   - Requisito: **Docker Desktop** en marcha. No hace falta Cursor.

### A2. Página pública (GitHub Pages)

Ya tienes:

https://miguelcaicedog-hue.github.io/tiktok_away/

TikTok exige Website / Terms / Privacy. Usa esa URL (o subpáginas si las creas).

### A3. Crear la app en TikTok Developers

1. Entra a [TikTok for Developers](https://developers.tiktok.com/) con la **cuenta TikTok de la liga**.
2. Crea una aplicación nueva (o abre una existente).
3. Usa modo **Sandbox** mientras pruebas.
4. En la app, rellena:
   - **Website URL:** `https://miguelcaicedog-hue.github.io/tiktok_away/`
   - **Terms of Service URL:** la misma (o `/terms` si existe)
   - **Privacy Policy URL:** la misma (o `/privacy` si existe)
5. Añade productos:
   - **Login Kit** (OAuth)
   - **Content Posting API** para **subir a borradores / inbox**
6. **No actives Direct Post** en esta versión: no sirve para música de Favoritos.
7. Habilita / solicita estos scopes:
   - `user.info.basic`
   - `video.upload`
8. Anota:
   - **Client Key**
   - **Client Secret**

El **Redirect URI** lo configurarás en la Parte B (después del primer arranque), porque sale del túnel.

### A4. Archivo `.env` en la raíz del proyecto

1. Copia `.env.example` a `.env` (si aún no existe).
2. Completa al menos:

```env
TIKTOK_CLIENT_KEY=tu_client_key
TIKTOK_CLIENT_SECRET=tu_client_secret
TIKTOK_SCOPES=user.info.basic,video.upload
TIKTOK_SUCCESS_REDIRECT=https://away/
TIKTOK_FFMPEG_MODE=docker-exec
TIKTOK_FFMPEG_CONTAINER=away-ffmpeg
```

3. **No hace falta** poner a mano `TIKTOK_REDIRECT_URI` ni el CORS del túnel: `scripts/tiktok-tunel.ps1` y `cloudflared-guard` los rellenan con la URL actual.

---

## Parte B — Cada vez que trabajes (arranque diario)

Desde la raíz del repositorio, con Docker Desktop en marcha. No hace falta Cursor.

### B1. Validar el túnel

```powershell
powershell -File scripts/tiktok-tunel.ps1 -SoloValidar
```

El script imprime `tunnel`, `tiktok-redirect`, `tunel-sano` y si `a-way-core` tiene el mismo Redirect URI (`core-alineado`). Código de salida `0` = túnel sano.

También puedes comprobarlo a mano:

```powershell
docker compose ps
docker logs away-cloudflared --tail 40
docker logs away-cloudflared-guard --tail 20
Get-Content .tiktok-tunnel-url
$url = (Get-Content .tiktok-tunnel-url -Raw).Trim()
curl.exe -sS -o NUL -w "%{http_code}" "$url/api/health"
```

`away-cloudflared` y `away-cloudflared-guard` deben estar `Up`. Cualquier código HTTP del túnel vale; `000` significa que el hostname está muerto.

### B1b. Levantar o recuperar el túnel

Si el túnel no está, no responde, o la API tiene un Redirect URI viejo:

```powershell
powershell -File scripts/tiktok-tunel.ps1
```

El script:

1. Levanta `ffmpeg`, `cloudflared` y `cloudflared-guard` si no están arriba
2. Reutiliza el túnel si responde; si está muerto, recrea `away-cloudflared`
3. Guarda la URL en `.tiktok-tunnel-url` y actualiza `TIKTOK_REDIRECT_URI` / CORS en `.env`
4. Si `a-way-core` corre en Docker y el Redirect URI no coincide, recrea solo ese contenedor

`APP_CIFRADO_LLAVE` tiene que estar en el entorno, o ya cargada en el contenedor de la API.

Si `cloudflared-guard` está `Up`, en uno o dos minutos también recrea un túnel caducado y alinea la API. Igual hay que actualizar el Redirect URI en TikTok si la URL cambió.

Al terminar verás algo así:

```text
tunnel=https://algo-aleatorio.trycloudflare.com
tiktok-redirect=https://algo-aleatorio.trycloudflare.com/api/tiktok/oauth/callback
tunel-sano=si
core-alineado=si
```

### B2. ¿Cuál es “la URL”? ¿Dónde la miro?

| Qué necesitas | Dónde está | Ejemplo |
| --- | --- | --- |
| Base del túnel | Línea `tunnel …` o archivo `.tiktok-tunnel-url` | `https://algo-aleatorio.trycloudflare.com` |
| **Redirect URI** (esto va en TikTok) | Línea `tiktok-redirect …` | `https://algo-aleatorio.trycloudflare.com/api/tiktok/oauth/callback` |

**Regla:** en TikTok Developers pegas **exactamente** el valor de `tiktok-redirect` (incluye `/api/tiktok/oauth/callback`).

También puedes abrir el archivo `.tiktok-tunnel-url` en la raíz del repo: ahí está solo la base; el Redirect URI es esa base + `/api/tiktok/oauth/callback`.

### B3. Pegar el Redirect URI en TikTok Developers

1. Portal → tu app → **Login Kit**.
2. Campo **Redirect URI** (o “Redirect URL”):
   - Pega el `tiktok-redirect` del paso B1.
   - Solo cámbialo si el `tunnel` es **distinto** al que ya tenías (si el contenedor `away-cloudflared` sigue arriba, la URL suele ser la misma).
3. Guarda.

> Si saltas este paso la primera vez (o cuando cambie el túnel), al pulsar “Conectar cuenta” en A-WAY el login de TikTok fallará.

### B4. Conectar la cuenta TikTok a la liga (en A-WAY)

Puedes iniciar sesión desde cualquiera de estos sitios (queda **guardada por liga** en la base):

**Opción A — pantalla Videos TikTok**

1. Abre https://away e inicia sesión en A-WAY.
2. Menú **Administración → Publicaciones → Videos TikTok**.
3. Si no hay sesión TikTok verás: *“No has iniciado sesión en TikTok en esta página”* → **Iniciar sesión**.
4. Autoriza en TikTok y vuelve a A-WAY; la cuenta queda ligada a la **liga seleccionada**.

**Opción B — ficha de Liga**

1. Menú **Competencia → Ligas** → **Editar** la liga.
2. Bloque **TikTok**:
   - Si dice “No conectada” → **Conectar cuenta**
   - Si ya hay otra cuenta → **Cambiar cuenta** o **Desconectar**
3. Autoriza en TikTok.

La sesión **no se pierde** al reiniciar A-WAY ni al cerrar el navegador, hasta que desconectes o cambies de cuenta.

### B5. Enviar videos a borradores

1. La liga debe tener **logo** (se estampa arriba a la izquierda).
2. Menú **Administración → Publicaciones → Videos TikTok**.
3. En “Ruta de videos” pega una carpeta absoluta **visible para la API** (ver abajo).
4. **Escanear** → revisa preview, descripción y checks (todos vienen marcados).
5. **Enviar a borradores TikTok** (como máximo 5 pendientes en TikTok).
6. En el **teléfono**, con la misma cuenta:
   - Abre la notificación / bandeja de borradores de TikTok
   - Elige música de **Favoritos**
   - Publica (o descarta)
7. Vuelve a A-WAY → selecciona esos videos → **Marcar publicado en TikTok**  
   Así liberas cupo y puedes enviar la siguiente oleada de hasta 5.

#### Ruta de videos: Docker vs Maven

La API lee la carpeta en **el proceso donde corre `a-way-core`**, no en el navegador.

| Cómo levantaste A-WAY | Qué ruta pegar | Ejemplo |
| --- | --- | --- |
| Docker (`docker compose` o API en contenedor) | Ruta **dentro del contenedor**, bajo el volumen `/away-data` (en el host: carpeta del volumen `a-way_away-volumns`, p. ej. `C:\Users\Usuario\a_way\VOLUMNS\…`) | Host: copia videos a `C:\Users\Usuario\a_way\VOLUMNS\videos\por_pasar` → en A-WAY: `/away-data/videos/por_pasar` |
| Maven + Vite (Java en el PC) | Ruta **de Windows** | `C:\Videos\por_pasar` |

Con Docker, una ruta tipo `C:\Videos\…` **falla** con “La ruta no es una carpeta válida”: el contenedor Linux no ve el disco `C:` de Windows, solo lo montado en `/away-data`.

#### Límite de TikTok (importante)

- No es “solo 5 videos al día para siempre”.
- Es: **máximo 5 borradores pendientes** (aún no publicados/descartados).
- Si publicas o descartas en la app y marcas en A-WAY, puedes seguir el mismo día (oleadas de 5).

---

## Parte C — Si algo falla

| Síntoma | Qué revisar |
| --- | --- |
| Fallo al iniciar cloudflared / sin URL de túnel | Docker Desktop en marcha; `docker logs away-cloudflared`; `powershell -File scripts/tiktok-tunel.ps1` |
| `ERR_NAME_NOT_RESOLVED` en trycloudflare | Túnel quick caducado: `powershell -File scripts/tiktok-tunel.ps1` o espera a `cloudflared-guard`; actualiza Redirect URI en TikTok |
| “Conectar cuenta” falla tras un túnel nuevo | `core-alineado=no`: ejecuta `scripts/tiktok-tunel.ps1` y pega el `tiktok-redirect` en TikTok |
| “Configura TIKTOK_CLIENT_KEY…” | Falta `.env` o variables; Client Key/Secret |
| Error al autorizar en TikTok / redirect inválido | El Redirect URI del portal **no coincide** con el `tiktok-redirect` de este arranque |
| Conectar cuenta abre TikTok pero no vuelve a A-WAY | Túnel caído, o redirect mal pegado, o `TIKTOK_SUCCESS_REDIRECT` distinto de `https://away/` |
| “La liga no tiene logo…” | Sube logo en la ficha de la liga |
| “ffmpeg no pudo…” / docker exec | `docker ps` debe mostrar `away-ffmpeg`; `docker compose up -d ffmpeg` |
| “La ruta no es una carpeta válida” | Docker: usa `/away-data/…` (copia videos al volumen en el host). Maven: usa `C:\…` real. Ver § B5 |
| Error de cupos / spam pending | Hay 5 en borrador: publica/descarta en TikTok y **Marcar publicado** en A-WAY |
| Preview no carga el video | La ruta del archivo ya no existe en disco (misma regla Docker vs host) |

---

## Parte D — Resumen rápido (chuleta)

```text
UNA VEZ
  Docker Desktop (incluye away-ffmpeg y away-cloudflared del compose)
  App TikTok (Sandbox) + Login Kit + Content Posting (drafts)
  Scopes: user.info.basic, video.upload
  .env con CLIENT_KEY y CLIENT_SECRET
  GitHub Pages como Website / ToS / Privacy

CADA ARRANQUE
  powershell -File scripts/tiktok-tunel.ps1
  Validar: powershell -File scripts/tiktok-tunel.ps1 -SoloValidar
  Si el túnel es nuevo: copiar "tiktok-redirect" → TikTok Developers → Login Kit
  (si aún no) Ligas → Conectar cuenta TikTok
  Publicaciones → Videos TikTok → escanear
    Docker: /away-data/...   |   Maven: C:\...
  → enviar (máx 5)
  En el móvil: Favoritos → publicar
  En A-WAY: Marcar publicado → siguiente oleada
```

---

## Parte E — Notas técnicas (opcional)

### Direct Post (`video.publish`) — por qué no lo usamos

- Publicaría sin abrir TikTok, pero **no puede** poner música de Favoritos.
- Solo admite Commercial Music Library.
- Exige más permisos y auditoría; hasta auditar suele quedar privado.

### Endpoints A-WAY

| Método | Ruta | Uso |
| --- | --- | --- |
| GET | `/api/tiktok/oauth/url?leagueId=` | Empieza OAuth |
| GET | `/api/tiktok/oauth/callback` | Callback (vía túnel) |
| GET | `/api/tiktok/oauth/estado?leagueId=` | ¿Conectada? |
| DELETE | `/api/tiktok/oauth?leagueId=` | Desconectar |
| POST | `/api/tiktok/videos/escanear` | Escanear carpeta |
| GET | `/api/tiktok/videos?leagueId=` | Cola |
| GET | `/api/tiktok/videos/{id}/preview` | Preview |
| POST | `/api/tiktok/videos/enviar` | Logo + subida a borradores |
| POST | `/api/tiktok/videos/marcar-publicado` | Liberar cupos |

### Estabilidad de la URL del túnel

- El servicio usa **quick tunnel** (`trycloudflare.com`).
- Si el contenedor sigue arriba **y** el túnel responde, se **reutiliza** la misma URL.
- Si el túnel caduca (hostname sin DNS / `Tunnel not found`), `cloudflared-guard` o `scripts/tiktok-tunel.ps1` recrean el túnel (URL nueva) y reinician la API con el redirect; hay que actualizar el Redirect URI en TikTok Developers.
- Para un hostname permanente (sin `trycloudflare`), haría falta un Named Tunnel con dominio propio (no cableado aún).
