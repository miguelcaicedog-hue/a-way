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

1. **ffmpeg** (estampa el logo de la liga en el video)
   - Con **`/do_docker_up_away`**: ya va **dentro de la imagen** de `a-way-core` (no hace falta instalarlo en Windows).
   - Con **`/do_vite_maven_up_away`**: instálalo en Windows (pasos abajo).

   #### Instalar ffmpeg en Windows (solo Maven/Vite)

   **Opción recomendada — winget** (Windows 10/11):

   1. Abre PowerShell.
   2. Ejecuta:
      ```powershell
      winget install --id Gyan.FFmpeg -e
      ```
   3. Cierra y vuelve a abrir PowerShell (para refrescar el PATH).
   4. Comprueba:
      ```powershell
      ffmpeg -version
      ```
      Debe mostrar la versión. Si responde “no se reconoce…”, el PATH aún no está actualizado: cierra todas las ventanas de terminal/Cursor y abre de nuevo.

   **Opción alternativa — ZIP desde GitHub** (si gyan.dev da 503 u otro error):

   1. Abre el mirror oficial de builds Windows:  
      https://github.com/GyanD/codexffmpeg/releases  
   2. En la release más reciente (p. ej. `9.1`), descarga el ZIP **essentials**:  
      `ffmpeg-*-essentials_build.zip`  
      Ejemplo directo (ajusta la versión si hay una más nueva):  
      https://github.com/GyanD/codexffmpeg/releases/download/9.1/ffmpeg-9.1-essentials_build.zip
   3. Descomprime, por ejemplo en `C:\Tools\ffmpeg`.
   4. Dentro debe existir `bin\ffmpeg.exe`  
      (ruta típica: `C:\Tools\ffmpeg\ffmpeg-9.1-essentials_build\bin\ffmpeg.exe` — muévelo o apunta a esa carpeta `bin`).
   5. Añade esa carpeta `bin` al PATH de Windows:
      - Configuración → Sistema → Acerca de → Configuración avanzada del sistema → Variables de entorno
      - En “Variables del usuario” o “del sistema”, edita `Path` → Nuevo → pega la ruta de `bin` → Aceptar
   6. Abre un PowerShell nuevo y ejecuta `ffmpeg -version`.

   **Otras opciones de instalador:**

   ```powershell
   scoop install ffmpeg
   # o
   choco install ffmpeg
   ```

   **Si no quieres tocar el PATH:** en el `.env` de la raíz del proyecto define la ruta absoluta:

   ```env
   FFMPEG_PATH=C:\Tools\ffmpeg\ffmpeg-9.1-essentials_build\bin\ffmpeg.exe
   ```

2. **cloudflared** (túnel HTTPS) — **contenedor Docker** del proyecto
   - No hace falta instalar cloudflared en Windows.
   - Está definido en `docker-compose.yml` (imagen `cloudflare/cloudflared`, contenedor `away-cloudflared`).
   - Apunta a `http://host.docker.internal:8080` (API publicada en el puerto 8080 del PC, ya sea Docker o Maven).
   - `/do_vite_maven_up_away` y `/do_docker_up_away` lo **levantan si no está corriendo**; si ya corre, **reutilizan** el mismo túnel (misma URL).
   - Requisito: **Docker Desktop** en marcha.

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
FFMPEG_PATH=ffmpeg
```

3. **No hace falta** poner a mano `TIKTOK_REDIRECT_URI` ni el CORS del túnel: los scripts de arranque los rellenan solos al levantar A-WAY.

---

## Parte B — Cada vez que trabajes (arranque diario)

Cada vez que uses `/do_vite_maven_up_away` o `/do_docker_up_away`, el script asegura el túnel Docker. Si `away-cloudflared` **ya estaba corriendo**, se reutiliza la misma URL; solo cambia si el contenedor se recrea.

### B1. Levantar A-WAY

En Cursor, ejecuta una de estas skills:

- `/do_vite_maven_up_away` (Maven + Vite), o
- `/do_docker_up_away` (contenedores API + web)

El script, entre otras cosas:

1. Si `away-cloudflared` no está arriba → `docker compose up -d cloudflared`
2. Si ya está arriba → reutiliza el túnel
3. Lee la URL pública de los logs del contenedor
4. Exporta `TIKTOK_REDIRECT_URI` y CORS
5. Guarda la base del túnel en `.tiktok-tunnel-url`

Al final verás líneas parecidas a:

```text
pantalla https://away
api http://localhost:8080/api/health
tunnel https://algo-aleatorio.trycloudflare.com
tiktok-redirect https://algo-aleatorio.trycloudflare.com/api/tiktok/oauth/callback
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

1. Abre https://away e inicia sesión.
2. Menú **Competencia → Ligas** → **Editar** la liga.
3. Bloque **TikTok**:
   - Si dice “No conectada” → **Conectar cuenta**
   - Si ya hay otra cuenta → **Cambiar cuenta** o **Desconectar**
4. Autoriza en la ventana/página de TikTok.
5. Deberías volver a A-WAY y ver la cuenta conectada (`@usuario`).

Eso queda **guardado por liga** (no lo pierdes al reiniciar), hasta que desconectes o cambies de cuenta.

### B5. Enviar videos a borradores

1. La liga debe tener **logo** (se estampa arriba a la izquierda).
2. Menú **Administración → Publicaciones → Videos TikTok**.
3. En “Ruta de videos” pega una carpeta absoluta, por ejemplo: `C:\Videos\Jornada5`
4. **Escanear** → revisa preview, descripción y checks (todos vienen marcados).
5. **Enviar a borradores TikTok** (como máximo 5 pendientes en TikTok).
6. En el **teléfono**, con la misma cuenta:
   - Abre la notificación / bandeja de borradores de TikTok
   - Elige música de **Favoritos**
   - Publica (o descarta)
7. Vuelve a A-WAY → selecciona esos videos → **Marcar publicado en TikTok**  
   Así liberas cupo y puedes enviar la siguiente oleada de hasta 5.

#### Límite de TikTok (importante)

- No es “solo 5 videos al día para siempre”.
- Es: **máximo 5 borradores pendientes** (aún no publicados/descartados).
- Si publicas o descartas en la app y marcas en A-WAY, puedes seguir el mismo día (oleadas de 5).

---

## Parte C — Si algo falla

| Síntoma | Qué revisar |
| --- | --- |
| Fallo al iniciar cloudflared / sin URL de túnel | Docker Desktop en marcha; `docker logs away-cloudflared`; `docker compose up -d cloudflared` |
| “Configura TIKTOK_CLIENT_KEY…” | Falta `.env` o variables; Client Key/Secret |
| Error al autorizar en TikTok / redirect inválido | El Redirect URI del portal **no coincide** con el `tiktok-redirect` de este arranque |
| Conectar cuenta abre TikTok pero no vuelve a A-WAY | Túnel caído, o redirect mal pegado, o `TIKTOK_SUCCESS_REDIRECT` distinto de `https://away/` |
| “La liga no tiene logo…” | Sube logo en la ficha de la liga |
| “ffmpeg no pudo…” | Local: `ffmpeg -version` o `FFMPEG_PATH`. Docker: rebuild de `a-way-core` (la imagen debe incluir ffmpeg) |
| Error de cupos / spam pending | Hay 5 en borrador: publica/descarta en TikTok y **Marcar publicado** en A-WAY |
| Preview no carga el video | La ruta del archivo ya no existe en disco |

---

## Parte D — Resumen rápido (chuleta)

```text
UNA VEZ
  Docker Desktop (incluye el túnel cloudflared del compose)
  ffmpeg en Windows solo si usas Maven/Vite (en Docker ya viene en la imagen)
  App TikTok (Sandbox) + Login Kit + Content Posting (drafts)
  Scopes: user.info.basic, video.upload
  .env con CLIENT_KEY y CLIENT_SECRET
  GitHub Pages como Website / ToS / Privacy

CADA ARRANQUE
  /do_vite_maven_up_away  (o docker)
  Si el túnel es nuevo: copiar "tiktok-redirect" → TikTok Developers → Login Kit
  (si aún no) Ligas → Conectar cuenta TikTok
  Publicaciones → Videos TikTok → escanear → enviar (máx 5)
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
- Mientras el contenedor `away-cloudflared` siga corriendo, los ups **reutilizan** la misma URL.
- Si borras/recreas el contenedor (`docker rm -f away-cloudflared`), saldrá una URL nueva y habrá que actualizar el Redirect URI en TikTok Developers.
- Para un hostname permanente (sin `trycloudflare`), haría falta un Named Tunnel con dominio propio (no cableado aún).
