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
  editionId: string
  idCarga: string | null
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

type Carga = {
  id: string
  leagueId: string
  editionId: string
  descripcion: string
  rutaEscaneo: string | null
  fechaCreacion: string | null
  videos: VideoCola[]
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

function fechaCorta(value: string | null) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString()
}

export function TikTokVideosScreen({
  profile,
  leagueId,
  editionId,
}: {
  profile: Profile
  leagueId: string
  editionId: string
}) {
  const [oauth, setOauth] = useState<OauthEstado | null>(null)
  const [cupos, setCupos] = useState<Cupos | null>(null)
  const [cargas, setCargas] = useState<Carga[]>([])
  const [rutas, setRutas] = useState<Record<string, string>>({})
  const [descripciones, setDescripciones] = useState<Record<string, string>>({})
  const [seleccion, setSeleccion] = useState<Record<string, boolean>>({})
  const [creando, setCreando] = useState(false)
  const [nuevaDescripcion, setNuevaDescripcion] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const writable = canWrite(profile)

  async function cargar() {
    if (!leagueId || !editionId) {
      setCargas([])
      setOauth(null)
      setCupos(null)
      return
    }
    const [estado, lista, cupo] = await Promise.all([
      api<OauthEstado>(`/api/tiktok/oauth/estado?leagueId=${leagueId}`),
      api<Carga[]>(`/api/tiktok/cargas?leagueId=${leagueId}&editionId=${editionId}`),
      api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`),
    ])
    setOauth(estado)
    setCargas(lista)
    setCupos(cupo)
    setDescripciones((prev) => {
      const next: Record<string, string> = {}
      for (const carga of lista) {
        next[carga.id] = prev[carga.id] ?? carga.descripcion
      }
      return next
    })
    setRutas((prev) => {
      const next: Record<string, string> = {}
      for (const carga of lista) {
        next[carga.id] = prev[carga.id] ?? carga.rutaEscaneo ?? ''
      }
      return next
    })
    setSeleccion((prev) => {
      const next: Record<string, boolean> = {}
      for (const carga of lista) {
        for (const video of carga.videos) {
          next[video.id] = prev[video.id] ?? true
        }
      }
      return next
    })
  }

  useEffect(() => {
    setError(null)
    setInfo(null)
    setCreando(false)
    setNuevaDescripcion('')
    const params = new URLSearchParams(window.location.search)
    const oauthOk = params.get('tiktok') === 'ok'
    if (oauthOk) {
      window.history.replaceState({}, '', window.location.pathname)
      setInfo('Sesión de TikTok guardada en esta liga.')
    }
    cargar().catch((reason: Error) => setError(reason.message))
  }, [leagueId, editionId])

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

  async function crearCarga(event: FormEvent) {
    event.preventDefault()
    if (!leagueId || !editionId) return
    const descripcion = nuevaDescripcion.trim()
    if (!descripcion) {
      setError('Escribe una descripción para la nueva carga')
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      await api<Carga>('/api/tiktok/cargas', {
        method: 'POST',
        body: JSON.stringify({ leagueId, editionId, descripcion }),
      })
      setCreando(false)
      setNuevaDescripcion('')
      await cargar()
      setInfo('Carga creada. Ya puedes escanear videos en ese bloque.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo crear la carga')
    } finally {
      setBusy(false)
    }
  }

  async function guardarDescripcionCarga(cargaId: string) {
    const descripcion = (descripciones[cargaId] ?? '').trim()
    if (!descripcion) {
      setError('La descripción de la carga es obligatoria')
      return
    }
    setError(null)
    try {
      const saved = await api<Carga>(`/api/tiktok/cargas/${cargaId}`, {
        method: 'PUT',
        body: JSON.stringify({ descripcion }),
      })
      setCargas((prev) => prev.map((item) => (item.id === cargaId ? saved : item)))
      setDescripciones((prev) => ({ ...prev, [cargaId]: saved.descripcion }))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar la descripción')
    }
  }

  async function escanear(cargaId: string, event: FormEvent) {
    event.preventDefault()
    const ruta = (rutas[cargaId] ?? '').trim()
    if (!ruta) {
      setError('Indica una ruta absoluta de carpeta')
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      const saved = await api<Carga>('/api/tiktok/videos/escanear', {
        method: 'POST',
        body: JSON.stringify({ idCarga: cargaId, ruta }),
      })
      setCargas((prev) => prev.map((item) => (item.id === cargaId ? saved : item)))
      setRutas((prev) => ({ ...prev, [cargaId]: saved.rutaEscaneo ?? ruta }))
      setSeleccion((prev) => {
        const next = { ...prev }
        for (const video of saved.videos) {
          next[video.id] = prev[video.id] ?? true
        }
        return next
      })
      setCupos(await api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`))
      setInfo(`Escaneo listo: ${saved.videos.length} video(s) en la carga.`)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo escanear')
    } finally {
      setBusy(false)
    }
  }

  function idsSeleccionadosDe(carga: Carga, estados: string[]) {
    return carga.videos
      .filter((row) => seleccion[row.id] && estados.includes(row.estadoTiktok))
      .map((row) => row.id)
  }

  async function enviar(carga: Carga) {
    const ids = idsSeleccionadosDe(carga, ['PENDIENTE', 'ERROR'])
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

  async function marcarPublicado(carga: Carga) {
    const ids = idsSeleccionadosDe(carga, ['EN_BORRADOR'])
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

  async function eliminarVideo(videoId: string, nombre: string) {
    if (!window.confirm(`¿Eliminar el video "${nombre}" de la carga?`)) {
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      await api(`/api/tiktok/videos/${videoId}`, { method: 'DELETE' })
      await cargar()
      setInfo('Video eliminado de la carga.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo eliminar el video')
    } finally {
      setBusy(false)
    }
  }

  function toggleTodos(carga: Carga, checked: boolean) {
    setSeleccion((prev) => {
      const next = { ...prev }
      for (const video of carga.videos) {
        next[video.id] = checked
      }
      return next
    })
  }

  const puedeOperar = useMemo(() => Boolean(leagueId && editionId), [leagueId, editionId])

  if (!leagueId || !editionId) {
    return (
      <section className="catalog">
        <p className="down">Selecciona una liga y una edición para gestionar videos de TikTok.</p>
      </section>
    )
  }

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
        Flujo: crea una carga con descripción → escanea la carpeta → envía hasta 5 borradores → en TikTok agrega
        música de Favoritos y publica → marca publicados aquí → siguiente oleada.
      </p>

      {writable && !creando && (
        <div className="actions">
          <button type="button" disabled={busy || !puedeOperar} onClick={() => setCreando(true)}>
            Crear nueva carga de videos
          </button>
        </div>
      )}

      {writable && creando && (
        <form className="tiktok-carga-nueva" onSubmit={crearCarga}>
          <label>
            Descripción de la carga
            <input
              value={nuevaDescripcion}
              onChange={(event) => setNuevaDescripcion(event.target.value)}
              placeholder="Ej. Jornada 5 — highlights"
              disabled={busy}
              autoFocus
            />
          </label>
          <div className="actions">
            <button type="submit" disabled={busy || !nuevaDescripcion.trim()}>
              Guardar carga
            </button>
            <button
              type="button"
              className="ghost"
              disabled={busy}
              onClick={() => {
                setCreando(false)
                setNuevaDescripcion('')
              }}
            >
              Cancelar
            </button>
          </div>
        </form>
      )}

      {cargas.length === 0 && !creando && (
        <p>No hay cargas en esta edición. Crea una carga y asígnale una descripción para empezar.</p>
      )}

      {cargas.map((carga) => {
        const descripcionOk = (descripciones[carga.id] ?? carga.descripcion).trim().length > 0
        const todosMarcados = carga.videos.length > 0 && carga.videos.every((row) => seleccion[row.id])
        const idsSeleccionados = carga.videos.filter((row) => seleccion[row.id]).map((row) => row.id)
        return (
          <article key={carga.id} className="tiktok-carga">
            <header className="tiktok-carga-cabecera">
              <div>
                <strong>{fechaCorta(carga.fechaCreacion)}</strong>
                {carga.rutaEscaneo && <div className="muted">Ruta: {carga.rutaEscaneo}</div>}
              </div>
              <label className="tiktok-carga-descripcion">
                Descripción
                <input
                  value={descripciones[carga.id] ?? carga.descripcion}
                  disabled={!writable || busy}
                  onChange={(event) =>
                    setDescripciones((prev) => ({ ...prev, [carga.id]: event.target.value }))
                  }
                  onBlur={() => {
                    if (writable) {
                      void guardarDescripcionCarga(carga.id)
                    }
                  }}
                />
              </label>
            </header>

            {descripcionOk ? (
              <>
                <form className="filtros" onSubmit={(event) => escanear(carga.id, event)}>
                  <label>
                    Ruta de videos
                    <input
                      value={rutas[carga.id] ?? ''}
                      onChange={(event) => setRutas((prev) => ({ ...prev, [carga.id]: event.target.value }))}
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
                    <button
                      type="button"
                      disabled={busy || !oauth?.conectada || idsSeleccionados.length === 0}
                      onClick={() => void enviar(carga)}
                    >
                      Enviar a borradores TikTok
                    </button>
                    <button
                      type="button"
                      className="ghost"
                      disabled={busy}
                      onClick={() => void marcarPublicado(carga)}
                    >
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
                          onChange={(event) => toggleTodos(carga, event.target.checked)}
                          aria-label="Seleccionar todos"
                        />
                      </th>
                      <th>Video</th>
                      <th>Tamaño</th>
                      <th>Estado</th>
                      <th>Preview</th>
                      <th>Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {carga.videos.map((row) => (
                      <tr key={row.id}>
                        <td>
                          <input
                            type="checkbox"
                            checked={!!seleccion[row.id]}
                            onChange={(event) =>
                              setSeleccion({ ...seleccion, [row.id]: event.target.checked })
                            }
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
                        <td>
                          {writable && (
                            <button
                              type="button"
                              className="ghost"
                              disabled={busy}
                              onClick={() => void eliminarVideo(row.id, row.nombreArchivo)}
                            >
                              Eliminar
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                    {carga.videos.length === 0 && (
                      <tr>
                        <td colSpan={6}>Sin videos. Escanea una carpeta en esta carga.</td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </>
            ) : (
              <p className="down">Guarda una descripción para habilitar el escaneo y la selección.</p>
            )}
          </article>
        )
      })}

      {info && <p className="ok">{info}</p>}
      {error && <p className="down">{error}</p>}
    </section>
  )
}
