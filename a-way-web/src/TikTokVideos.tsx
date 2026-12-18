import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { api } from './api'

type Profile = {
  master: boolean
  memberships: { role: string }[]
}

type OauthEstado = {
  conectada: boolean
  openId: string | null
  displayName: string | null
  username: string | null
  avatarUrl: string | null
}

type Cupos = {
  enBorrador: number
  limite: number
  disponibles: number
  pendientesLocales: number
}

type VideoCola = {
  id: string
  leagueId: string
  nombreArchivo: string
  rutaArchivo: string
  hashArchivo: string
  descripcion: string | null
  tamanoBytes: number | null
  estadoTiktok: string
  publishId: string | null
  mensajeError: string | null
  yaProcesadoAntes: boolean
  fechaEnvio: string | null
  fechaPublicadoApp: string | null
}

type EnvioResultado = {
  id: string
  nombreArchivo: string
  ok: boolean
  estadoTiktok: string
  mensaje: string
}

function canWrite(profile: Profile) {
  return profile.master || profile.memberships.some((item) => item.role === 'ADMINISTRATIVO')
}

function etiquetaEstado(estado: string) {
  if (estado === 'EN_BORRADOR') return 'En borrador TikTok'
  if (estado === 'PUBLICADO_EN_APP') return 'Publicado en app'
  if (estado === 'ERROR') return 'Error'
  return 'Pendiente'
}

function bytesLabel(value: number | null) {
  if (value == null) return '—'
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(0)} KB`
  return `${(value / (1024 * 1024)).toFixed(1)} MB`
}

export function TikTokVideosScreen({ profile, leagueId }: { profile: Profile; leagueId: string }) {
  const [ruta, setRuta] = useState('')
  const [oauth, setOauth] = useState<OauthEstado | null>(null)
  const [cupos, setCupos] = useState<Cupos | null>(null)
  const [rows, setRows] = useState<VideoCola[]>([])
  const [seleccion, setSeleccion] = useState<Record<string, boolean>>({})
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const writable = canWrite(profile)

  const idsSeleccionados = useMemo(
    () => rows.filter((row) => seleccion[row.id]).map((row) => row.id),
    [rows, seleccion],
  )

  async function cargar() {
    if (!leagueId) {
      setRows([])
      setOauth(null)
      setCupos(null)
      return
    }
    const [estado, lista, cupo] = await Promise.all([
      api<OauthEstado>(`/api/tiktok/oauth/estado?leagueId=${leagueId}`),
      api<VideoCola[]>(`/api/tiktok/videos?leagueId=${leagueId}`),
      api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`),
    ])
    setOauth(estado)
    setRows(lista)
    setCupos(cupo)
    setSeleccion((prev) => {
      const next: Record<string, boolean> = {}
      for (const row of lista) {
        next[row.id] = prev[row.id] ?? true
      }
      return next
    })
  }

  useEffect(() => {
    setError(null)
    setInfo(null)
    const params = new URLSearchParams(window.location.search)
    const oauthOk = params.get('tiktok') === 'ok'
    if (oauthOk) {
      window.history.replaceState({}, '', window.location.pathname)
      setInfo('Sesión de TikTok guardada en esta liga.')
    }
    cargar().catch((reason: Error) => setError(reason.message))
  }, [leagueId])

  async function iniciarSesionTiktok() {
    if (!leagueId || !writable) return
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      const { url } = await api<{ url: string }>(`/api/tiktok/oauth/url?leagueId=${leagueId}`)
      window.location.href = url
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo iniciar sesión en TikTok')
      setBusy(false)
    }
  }

  async function escanear(event: FormEvent) {
    event.preventDefault()
    if (!leagueId || !ruta.trim()) {
      setError('Indica una ruta absoluta de carpeta')
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      const lista = await api<VideoCola[]>('/api/tiktok/videos/escanear', {
        method: 'POST',
        body: JSON.stringify({ leagueId, ruta: ruta.trim() }),
      })
      setRows(lista)
      setSeleccion(Object.fromEntries(lista.map((row) => [row.id, true])))
      setCupos(await api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`))
      setInfo(`Se cargaron ${lista.length} video(s) en la cola.`)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo escanear')
    } finally {
      setBusy(false)
    }
  }

  async function guardarDescripcion(id: string, descripcion: string) {
    setError(null)
    try {
      const saved = await api<VideoCola>(`/api/tiktok/videos/${id}`, {
        method: 'PUT',
        body: JSON.stringify({ descripcion }),
      })
      setRows((prev) => prev.map((row) => (row.id === id ? saved : row)))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar la descripción')
    }
  }

  async function enviar() {
    const ids = rows
      .filter((row) => seleccion[row.id] && (row.estadoTiktok === 'PENDIENTE' || row.estadoTiktok === 'ERROR'))
      .map((row) => row.id)
    if (ids.length === 0) {
      setError('Selecciona videos pendientes para enviar')
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      const resultados = await api<EnvioResultado[]>('/api/tiktok/videos/enviar', {
        method: 'POST',
        body: JSON.stringify({ ids }),
      })
      await cargar()
      const ok = resultados.filter((item) => item.ok).length
      const fail = resultados.length - ok
      setInfo(`Enviados a borradores: ${ok}. Fallidos: ${fail}. Abre TikTok, agrega música de Favoritos y publica.`)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo enviar a TikTok')
    } finally {
      setBusy(false)
    }
  }

  async function marcarPublicado() {
    const ids = rows.filter((row) => seleccion[row.id] && row.estadoTiktok === 'EN_BORRADOR').map((row) => row.id)
    if (ids.length === 0) {
      setError('Selecciona videos en borrador para marcar como publicados')
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      await api('/api/tiktok/videos/marcar-publicado', {
        method: 'POST',
        body: JSON.stringify({ ids }),
      })
      await cargar()
      setInfo('Cupos liberados. Ya puedes enviar la siguiente oleada.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo marcar como publicado')
    } finally {
      setBusy(false)
    }
  }

  function toggleTodos(checked: boolean) {
    setSeleccion(Object.fromEntries(rows.map((row) => [row.id, checked])))
  }

  if (!leagueId) {
    return (
      <section className="catalog">
        <p className="down">Selecciona una liga para gestionar videos de TikTok.</p>
      </section>
    )
  }

  const todosMarcados = rows.length > 0 && rows.every((row) => seleccion[row.id])

  return (
    <section className="catalog">
      {oauth == null ? null : !oauth.conectada ? (
        <div className="tiktok-cuenta tiktok-sesion-aviso">
          <p className="down">
            No has iniciado sesión en TikTok en esta página. La sesión queda guardada en la liga seleccionada.
          </p>
          {writable && (
            <button type="button" disabled={busy} onClick={iniciarSesionTiktok}>
              Iniciar sesión
            </button>
          )}
        </div>
      ) : (
        <div className="tiktok-cuenta">
          {oauth.avatarUrl && <img src={oauth.avatarUrl} alt="" />}
          <p>
            Cuenta TikTok: @{oauth.username || oauth.displayName || 'conectada'}
            <span className="ok"> · sesión guardada en esta liga</span>
          </p>
          {writable && (
            <button type="button" className="ghost" disabled={busy} onClick={iniciarSesionTiktok}>
              Cambiar cuenta
            </button>
          )}
        </div>
      )}
      {cupos && (
        <p className="ok">
          Cupos TikTok: {cupos.enBorrador}/{cupos.limite} en borrador · {cupos.pendientesLocales} pendientes locales ·
          puedes enviar {cupos.disponibles} más
        </p>
      )}
      <p>
        Flujo: inicia sesión (si hace falta) → escanea la carpeta → envía hasta 5 borradores → en TikTok agrega
        música de Favoritos y publica → marca publicados aquí → siguiente oleada.
      </p>

      <form className="filtros" onSubmit={escanear}>
        <label>
          Ruta de videos
          <input
            value={ruta}
            onChange={(event) => setRuta(event.target.value)}
            placeholder="C:\Videos\Jornada5"
            disabled={!writable || busy}
          />
        </label>
        {writable && (
          <button type="submit" disabled={busy}>
            Escanear
          </button>
        )}
      </form>

      {writable && (
        <div className="actions">
          <button type="button" disabled={busy || !oauth?.conectada || idsSeleccionados.length === 0} onClick={enviar}>
            Enviar a borradores TikTok
          </button>
          <button type="button" className="ghost" disabled={busy} onClick={marcarPublicado}>
            Marcar publicado en TikTok
          </button>
        </div>
      )}

      <table>
        <thead>
          <tr>
            <th>
              <input
                type="checkbox"
                checked={todosMarcados}
                onChange={(event) => toggleTodos(event.target.checked)}
                aria-label="Seleccionar todos"
              />
            </th>
            <th>Video</th>
            <th>Descripción</th>
            <th>Tamaño</th>
            <th>Estado</th>
            <th>Preview</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>
                <input
                  type="checkbox"
                  checked={!!seleccion[row.id]}
                  onChange={(event) => setSeleccion({ ...seleccion, [row.id]: event.target.checked })}
                />
              </td>
              <td>
                <div>{row.nombreArchivo}</div>
                {row.yaProcesadoAntes && (
                  <span className="down" title="Este video ya fue procesado antes">
                    Ya procesado
                  </span>
                )}
                {row.mensajeError && <div className="down">{row.mensajeError}</div>}
              </td>
              <td>
                <input
                  value={row.descripcion ?? ''}
                  disabled={!writable || busy}
                  onChange={(event) =>
                    setRows((prev) =>
                      prev.map((item) => (item.id === row.id ? { ...item, descripcion: event.target.value } : item)),
                    )
                  }
                  onBlur={(event) => {
                    if (writable) {
                      void guardarDescripcion(row.id, event.target.value)
                    }
                  }}
                />
              </td>
              <td>{bytesLabel(row.tamanoBytes)}</td>
              <td>{etiquetaEstado(row.estadoTiktok)}</td>
              <td>
                <video
                  className="tiktok-preview"
                  controls
                  preload="metadata"
                  src={`/api/tiktok/videos/${row.id}/preview`}
                />
              </td>
            </tr>
          ))}
          {rows.length === 0 && (
            <tr>
              <td colSpan={6}>No hay videos en la cola. Escanea una carpeta.</td>
            </tr>
          )}
        </tbody>
      </table>

      {info && <p className="ok">{info}</p>}
      {error && <p className="down">{error}</p>}
    </section>
  )
}
