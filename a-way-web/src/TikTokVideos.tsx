import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { api } from './api'
import { puedeFuncionalidad } from './funcionalidades'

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
  estadoRemotoTiktok: string | null
  etiquetaEstadoRemoto: string | null
  publishId: string | null
  mensajeError: string | null
  yaProcesadoAntes: boolean
  fechaEnvio: string | null
  fechaPublicadoApp: string | null
}

type ResumenCarga = {
  cargados: number
  pendientes: number
  publicados: number
  fallidos: number
}

type Carga = {
  id: string
  leagueId: string
  editionId: string
  descripcion: string
  rutaEscaneo: string | null
  fechaCreacion: string | null
  estado: string
  resumen: ResumenCarga
  videos: VideoCola[]
}

type TrabajoEnvio = {
  id: string
  idCarga: string
  estadoTrabajo: string
  mensaje: string | null
  fechaInicio: string | null
  fechaFin: string | null
}

type ProgresoTotal = {
  hecho: number
  total: number
  nombre: string
}

type ProgresoVideo = {
  fase: 'pendiente' | 'enviando' | 'ok' | 'error'
  mensaje?: string
}

function etiquetaTrabajo(estado: string) {
  if (estado === 'CORRIENDO') return 'Envío automático en curso'
  if (estado === 'PAUSADO') return 'Envío automático pausado'
  if (estado === 'CANCELADO') return 'Envío automático cancelado'
  if (estado === 'TERMINADO') return 'Envío automático terminado'
  return estado
}

function progresoDesdeVideos(videos: VideoCola[], ids: string[]): {
  total: ProgresoTotal | null
  porVideo: Record<string, ProgresoVideo>
} {
  const objetivo = ids.length > 0 ? videos.filter((v) => ids.includes(v.id)) : videos
  const porVideo: Record<string, ProgresoVideo> = {}
  let hecho = 0
  let nombre = ''
  for (const video of objetivo) {
    if (video.estadoTiktok === 'EN_BORRADOR' || video.estadoTiktok === 'PUBLICADO_EN_APP') {
      porVideo[video.id] = { fase: 'ok' }
      hecho += 1
    } else if (video.estadoTiktok === 'ERROR' || video.estadoTiktok === 'ELIMINADO_EN_TIKTOK') {
      porVideo[video.id] = { fase: 'error', mensaje: video.mensajeError ?? undefined }
      hecho += 1
    } else {
      porVideo[video.id] = { fase: 'pendiente' }
      if (!nombre) nombre = video.nombreArchivo
    }
  }
  return {
    total:
      objetivo.length === 0
        ? null
        : {
            hecho,
            total: objetivo.length,
            nombre: nombre || 'esperando cupo…',
          },
    porVideo,
  }
}

function canWrite(profile: Profile) {
  return profile.master || profile.memberships.some((item) => item.role === 'ADMINISTRATIVO' || item.role === 'ASISTENTE')
}

function etiquetaEstado(estado: string) {
  if (estado === 'EN_BORRADOR') return 'En borrador'
  if (estado === 'PUBLICADO_EN_APP') return 'Publicado'
  if (estado === 'ERROR') return 'Error'
  if (estado === 'ELIMINADO_EN_TIKTOK') return 'Eliminado en TikTok'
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

function resumenDe(carga: Carga): ResumenCarga {
  return (
    carga.resumen ?? {
      cargados: carga.videos.length,
      pendientes: 0,
      publicados: 0,
      fallidos: 0,
    }
  )
}

function claseEstadoRemoto(status: string | null | undefined) {
  if (status === 'PUBLISH_COMPLETE') return 'tiktok-estado-pub'
  if (status === 'FAILED' || status === 'NOT_FOUND') return 'tiktok-estado-fail'
  if (status === 'SEND_TO_USER_INBOX') return 'tiktok-estado-pend'
  return ''
}

function ResumenCargaBlock({ resumen }: { resumen: ResumenCarga }) {
  return (
    <div className="tiktok-resumen" aria-label="Resumen de la carga">
      <div>
        <strong>{resumen.cargados}</strong>
        <span>Cargados</span>
      </div>
      <div className="tiktok-estado-pend">
        <strong>{resumen.pendientes}</strong>
        <span>Pendientes</span>
      </div>
      <div className="tiktok-estado-pub">
        <strong>{resumen.publicados}</strong>
        <span>Publicados</span>
      </div>
      <div className="tiktok-estado-fail">
        <strong>{resumen.fallidos}</strong>
        <span>Fallidos</span>
      </div>
    </div>
  )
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
  const [cargaIdActiva, setCargaIdActiva] = useState<string | null>(null)
  const [ruta, setRuta] = useState('')
  const [descripcionEdicion, setDescripcionEdicion] = useState('')
  const [seleccion, setSeleccion] = useState<Record<string, boolean>>({})
  const [creando, setCreando] = useState(false)
  const [nuevaDescripcion, setNuevaDescripcion] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [info, setInfo] = useState<string | null>(null)
  const [busy, setBusy] = useState(false)
  const [progresoTotal, setProgresoTotal] = useState<ProgresoTotal | null>(null)
  const [progresoVideos, setProgresoVideos] = useState<Record<string, ProgresoVideo>>({})
  const [trabajoEnvio, setTrabajoEnvio] = useState<TrabajoEnvio | null>(null)
  const [idsTrabajo, setIdsTrabajo] = useState<string[]>([])
  const [filtroFecha, setFiltroFecha] = useState('')
  const [filtroDescripcion, setFiltroDescripcion] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVO')
  const writable = canWrite(profile)
  const trabajoActivo =
    trabajoEnvio?.estadoTrabajo === 'CORRIENDO' || trabajoEnvio?.estadoTrabajo === 'PAUSADO'

  const cargasFiltradas = useMemo(() => {
    const desc = filtroDescripcion.trim().toLowerCase()
    return cargas.filter((carga) => {
      if (filtroEstado !== 'TODOS' && (carga.estado || 'ACTIVO') !== filtroEstado) {
        return false
      }
      if (desc && !(carga.descripcion || '').toLowerCase().includes(desc)) {
        return false
      }
      if (filtroFecha) {
        if (!carga.fechaCreacion) return false
        const local = new Date(carga.fechaCreacion)
        if (Number.isNaN(local.getTime())) return false
        const y = local.getFullYear()
        const m = String(local.getMonth() + 1).padStart(2, '0')
        const d = String(local.getDate()).padStart(2, '0')
        if (`${y}-${m}-${d}` !== filtroFecha) return false
      }
      return true
    })
  }, [cargas, filtroFecha, filtroDescripcion, filtroEstado])

  const cargaActiva = useMemo(
    () => cargas.find((item) => item.id === cargaIdActiva) ?? null,
    [cargas, cargaIdActiva],
  )

  async function cargar(preferCargaId?: string | null) {
    if (!leagueId || !editionId) {
      setCargas([])
      setOauth(null)
      setCupos(null)
      setCargaIdActiva(null)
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

    const mantener =
      preferCargaId !== undefined
        ? preferCargaId
        : cargaIdActiva && lista.some((item) => item.id === cargaIdActiva)
          ? cargaIdActiva
          : null
    const activa = mantener && lista.some((item) => item.id === mantener) ? mantener : null
    setCargaIdActiva(activa)

    const carga = activa ? lista.find((item) => item.id === activa) : null
    if (carga) {
      setDescripcionEdicion(carga.descripcion)
      setRuta(carga.rutaEscaneo ?? '')
      setSeleccion((prev) => {
        const next: Record<string, boolean> = {}
        for (const video of carga.videos) {
          next[video.id] = prev[video.id] ?? true
        }
        return next
      })
      try {
        const trabajo = await api<TrabajoEnvio | undefined>(`/api/tiktok/cargas/${carga.id}/envio-auto`)
        setTrabajoEnvio(trabajo ?? null)
      } catch {
        setTrabajoEnvio(null)
      }
    } else {
      setDescripcionEdicion('')
      setRuta('')
      setSeleccion({})
      setTrabajoEnvio(null)
      setIdsTrabajo([])
    }
  }

  useEffect(() => {
    setError(null)
    setInfo(null)
    setCreando(false)
    setNuevaDescripcion('')
    setCargaIdActiva(null)
    setProgresoTotal(null)
    setProgresoVideos({})
    setTrabajoEnvio(null)
    setIdsTrabajo([])
    setFiltroFecha('')
    setFiltroDescripcion('')
    setFiltroEstado('ACTIVO')
    const params = new URLSearchParams(window.location.search)
    const oauthOk = params.get('tiktok') === 'ok'
    if (oauthOk) {
      window.history.replaceState({}, '', window.location.pathname)
      setInfo('Sesión de TikTok guardada en esta liga.')
    }
    cargar(null).catch((reason: Error) => setError(reason.message))
  }, [leagueId, editionId])

  function abrirCarga(carga: Carga) {
    if (cargaIdActiva === carga.id) {
      setCargaIdActiva(null)
      setDescripcionEdicion('')
      setRuta('')
      setSeleccion({})
      setTrabajoEnvio(null)
      setIdsTrabajo([])
      setProgresoTotal(null)
      setProgresoVideos({})
      return
    }
    setCargaIdActiva(carga.id)
    setDescripcionEdicion(carga.descripcion)
    setRuta(carga.rutaEscaneo ?? '')
    setSeleccion(Object.fromEntries(carga.videos.map((video) => [video.id, true])))
    setCreando(false)
    setError(null)
    setInfo(null)
    setProgresoTotal(null)
    setProgresoVideos({})
    setIdsTrabajo([])
    api<TrabajoEnvio | undefined>(`/api/tiktok/cargas/${carga.id}/envio-auto`)
      .then((trabajo) => setTrabajoEnvio(trabajo ?? null))
      .catch(() => setTrabajoEnvio(null))
  }

  useEffect(() => {
    if (!cargaIdActiva || !trabajoActivo) return
    let cancelled = false
    const tick = async () => {
      try {
        const [trabajo, cupo] = await Promise.all([
          api<TrabajoEnvio | undefined>(`/api/tiktok/cargas/${cargaIdActiva}/envio-auto`),
          api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`),
        ])
        if (cancelled) return
        setTrabajoEnvio(trabajo ?? null)
        setCupos(cupo)
        await cargar(cargaIdActiva)
        if (cancelled) return
      } catch {
        /* poll silencioso */
      }
    }
    const id = window.setInterval(() => void tick(), 8000)
    return () => {
      cancelled = true
      window.clearInterval(id)
    }
  }, [cargaIdActiva, trabajoActivo, leagueId])

  useEffect(() => {
    if (!cargaActiva || !trabajoActivo) return
    const { total, porVideo } = progresoDesdeVideos(cargaActiva.videos, idsTrabajo)
    setProgresoTotal(total)
    setProgresoVideos(porVideo)
  }, [cargaActiva, trabajoActivo, idsTrabajo])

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
      await cargar(null)
      setInfo('Carga creada. Selecciónala en el listado para escanear videos.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo crear la carga')
    } finally {
      setBusy(false)
    }
  }

  async function guardarDescripcionCarga() {
    if (!cargaActiva) return
    const descripcion = descripcionEdicion.trim()
    if (!descripcion) {
      setError('La descripción de la carga es obligatoria')
      return
    }
    setError(null)
    try {
      const saved = await api<Carga>(`/api/tiktok/cargas/${cargaActiva.id}`, {
        method: 'PUT',
        body: JSON.stringify({ descripcion }),
      })
      setCargas((prev) => prev.map((item) => (item.id === saved.id ? saved : item)))
      setDescripcionEdicion(saved.descripcion)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar la descripción')
    }
  }

  async function escanear(event: FormEvent) {
    event.preventDefault()
    if (!cargaActiva) return
    const rutaTrim = ruta.trim()
    if (!rutaTrim) {
      setError('Indica una ruta absoluta de carpeta')
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      const saved = await api<Carga>('/api/tiktok/videos/escanear', {
        method: 'POST',
        body: JSON.stringify({ idCarga: cargaActiva.id, ruta: rutaTrim }),
      })
      setCargas((prev) => prev.map((item) => (item.id === saved.id ? saved : item)))
      setRuta(saved.rutaEscaneo ?? rutaTrim)
      setSeleccion(Object.fromEntries(saved.videos.map((video) => [video.id, true])))
      setCupos(await api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`))
      setInfo(`Escaneo listo: ${saved.videos.length} video(s) en la carga.`)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo escanear')
    } finally {
      setBusy(false)
    }
  }

  function idsSeleccionados(estados: string[]) {
    if (!cargaActiva) return []
    return cargaActiva.videos
      .filter((row) => seleccion[row.id] && estados.includes(row.estadoTiktok))
      .map((row) => row.id)
  }

  async function enviar() {
    if (!cargaActiva) return
    if (trabajoEnvio?.estadoTrabajo === 'CORRIENDO') {
      setError('Ya hay un envío automático en curso para esta carga.')
      return
    }
    const colaIds = cargaActiva.videos
      .filter(
        (row) =>
          seleccion[row.id] &&
          (row.estadoTiktok === 'PENDIENTE' ||
            row.estadoTiktok === 'ERROR' ||
            row.estadoTiktok === 'ELIMINADO_EN_TIKTOK'),
      )
      .map((row) => row.id)
    if (colaIds.length === 0) {
      setError('Selecciona videos pendientes para enviar')
      return
    }

    setBusy(true)
    setError(null)
    setInfo(null)
    setIdsTrabajo(colaIds)
    setProgresoVideos(Object.fromEntries(colaIds.map((id) => [id, { fase: 'pendiente' as const }])))
    setProgresoTotal({
      hecho: 0,
      total: colaIds.length,
      nombre: cargaActiva.videos.find((item) => item.id === colaIds[0])?.nombreArchivo ?? '',
    })

    try {
      const trabajo = await api<TrabajoEnvio>(`/api/tiktok/cargas/${cargaActiva.id}/envio-auto/iniciar`, {
        method: 'POST',
        body: JSON.stringify({ ids: colaIds }),
      })
      setTrabajoEnvio(trabajo)
      setCupos(await api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`))
      await cargar(cargaActiva.id)
      setInfo(
        trabajo.estadoTrabajo === 'TERMINADO'
          ? 'Envío automático terminado.'
          : 'Demonio de envío iniciado. Puedes cerrar el navegador; el servidor sigue enviando al liberar cupo (PUBLISH_COMPLETE).',
      )
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo iniciar el envío automático')
      setProgresoTotal(null)
      setProgresoVideos({})
      setIdsTrabajo([])
    } finally {
      setBusy(false)
    }
  }

  async function pausarEnvio() {
    if (!cargaActiva) return
    setBusy(true)
    setError(null)
    try {
      const trabajo = await api<TrabajoEnvio>(`/api/tiktok/cargas/${cargaActiva.id}/envio-auto/pausar`, {
        method: 'POST',
      })
      setTrabajoEnvio(trabajo)
      setInfo('Envío automático pausado.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo pausar')
    } finally {
      setBusy(false)
    }
  }

  async function reanudarEnvio() {
    if (!cargaActiva) return
    setBusy(true)
    setError(null)
    try {
      const trabajo = await api<TrabajoEnvio>(`/api/tiktok/cargas/${cargaActiva.id}/envio-auto/reanudar`, {
        method: 'POST',
      })
      setTrabajoEnvio(trabajo)
      await cargar(cargaActiva.id)
      setInfo('Envío automático reanudado.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo reanudar')
    } finally {
      setBusy(false)
    }
  }

  async function cancelarEnvio() {
    if (!cargaActiva) return
    setBusy(true)
    setError(null)
    try {
      const trabajo = await api<TrabajoEnvio>(`/api/tiktok/cargas/${cargaActiva.id}/envio-auto/cancelar`, {
        method: 'POST',
      })
      setTrabajoEnvio(trabajo)
      setInfo('Envío automático cancelado. Los borradores ya enviados se mantienen.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo cancelar')
    } finally {
      setBusy(false)
    }
  }

  async function marcarPublicado() {
    if (!cargaActiva) return
    const ids = idsSeleccionados(['EN_BORRADOR'])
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
      await cargar(cargaActiva.id)
      setInfo('Cupos liberados. Ya puedes enviar la siguiente oleada.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo marcar como publicado')
    } finally {
      setBusy(false)
    }
  }

  async function eliminarCarga(carga: Carga) {
    if (!writable) return
    if (
      !window.confirm(
        `¿Inactivar la carga "${carga.descripcion}"? Sus videos quedan liberados para escanearlos de nuevo en otra carga.`,
      )
    ) {
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      await api(`/api/tiktok/cargas/${carga.id}`, { method: 'DELETE' })
      if (cargaIdActiva === carga.id) {
        setCargaIdActiva(null)
        setTrabajoEnvio(null)
        setIdsTrabajo([])
        setProgresoTotal(null)
        setProgresoVideos({})
      }
      await cargar(null)
      setInfo('Carga inactivada.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar la carga')
    } finally {
      setBusy(false)
    }
  }

  async function eliminarVideo(videoId: string, nombre: string) {
    if (!cargaActiva) return
    if (!window.confirm(`¿Eliminar el video "${nombre}" de la carga?`)) {
      return
    }
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      await api(`/api/tiktok/videos/${videoId}`, { method: 'DELETE' })
      await cargar(cargaActiva.id)
      setInfo('Video eliminado de la carga.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo eliminar el video')
    } finally {
      setBusy(false)
    }
  }

  async function sincronizarEstados() {
    if (!cargaActiva) return
    setBusy(true)
    setError(null)
    setInfo(null)
    try {
      const saved = await api<Carga>(`/api/tiktok/cargas/${cargaActiva.id}/sincronizar-estados`, {
        method: 'POST',
      })
      setCargas((prev) => prev.map((item) => (item.id === saved.id ? saved : item)))
      setCupos(await api<Cupos>(`/api/tiktok/videos/cupos?leagueId=${leagueId}`))
      setInfo('Estados de TikTok actualizados.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudieron sincronizar los estados')
    } finally {
      setBusy(false)
    }
  }

  function toggleTodos(checked: boolean) {
    if (!cargaActiva) return
    setSeleccion(Object.fromEntries(cargaActiva.videos.map((video) => [video.id, checked])))
  }

  if (!leagueId || !editionId) {
    return (
      <section className="catalog">
        <p className="down">Selecciona una liga y una edición para gestionar videos de TikTok.</p>
      </section>
    )
  }

  const todosMarcados =
    !!cargaActiva &&
    cargaActiva.videos.length > 0 &&
    cargaActiva.videos.every((row) => seleccion[row.id])
  const idsMarcados = cargaActiva?.videos.filter((row) => seleccion[row.id]).map((row) => row.id) ?? []

  return (
    <section className="catalog tiktok-screen">
      <div className="tiktok-toolbar">
        {oauth == null ? null : !oauth.conectada ? (
          <div className="tiktok-cuenta tiktok-sesion-aviso">
            <p className="down">Sin sesión TikTok en esta liga.</p>
            {writable && puedeFuncionalidad('tiktok-videos:iniciar-sesion') && (
              <button type="button" disabled={busy} onClick={iniciarSesionTiktok}>
                Iniciar sesión
              </button>
            )}
          </div>
        ) : (
          <div className="tiktok-cuenta">
            {oauth.avatarUrl && <img src={oauth.avatarUrl} alt="" />}
            <p>
              @{oauth.username || oauth.displayName || 'conectada'}
              <span className="ok"> · sesión guardada</span>
            </p>
            {writable && puedeFuncionalidad('tiktok-videos:cambiar-cuenta') && (
              <button type="button" className="ghost" disabled={busy} onClick={iniciarSesionTiktok}>
                Cambiar cuenta
              </button>
            )}
          </div>
        )}
        {cupos && (
          <p className="tiktok-cupos ok">
            Cupos {cupos.enBorrador}/{cupos.limite} · {cupos.pendientesLocales} pendientes · puedes enviar{' '}
            {cupos.disponibles}
          </p>
        )}
      </div>

      <p className="tiktok-flujo">
        Crea una carga → ábrela → escanea → envía hasta 5 borradores → publica en TikTok → marca publicados aquí.
      </p>

      <div className="tiktok-list-header">
        <h3>Cargas de videos</h3>
        {writable && !creando && puedeFuncionalidad('tiktok-videos:crear-carga') && (
          <button type="button" disabled={busy} onClick={() => setCreando(true)}>
            Crear nueva carga
          </button>
        )}
      </div>

      {writable && creando && (
        <form className="tiktok-carga-nueva filtros" onSubmit={crearCarga}>
          <label>
            Descripción
            <input
              value={nuevaDescripcion}
              onChange={(event) => setNuevaDescripcion(event.target.value)}
              placeholder="Ej. Jornada 5 — highlights"
              disabled={busy}
              autoFocus
            />
          </label>
          <div className="actions">
            {puedeFuncionalidad('tiktok-videos:guardar-carga') && (
            <button type="submit" disabled={busy || !nuevaDescripcion.trim()}>
              Guardar
            </button>
            )}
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

      <form className="filtros tiktok-cargas-filtros" onSubmit={(event) => event.preventDefault()}>
        <label>
          Fecha
          <input
            type="date"
            value={filtroFecha}
            onChange={(event) => setFiltroFecha(event.target.value)}
          />
        </label>
        <label>
          Descripción
          <input
            value={filtroDescripcion}
            onChange={(event) => setFiltroDescripcion(event.target.value)}
            placeholder="Buscar descripción"
          />
        </label>
        <label>
          Estado
          <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
            <option value="ACTIVO">Activos</option>
            <option value="INACTIVO">Inactivos</option>
            <option value="TODOS">Todos</option>
          </select>
        </label>
      </form>

      <table className="tiktok-cargas-tabla">
        <thead>
          <tr>
            <th>Fecha</th>
            <th>Descripción</th>
            <th>Estado</th>
            <th>Resumen</th>
            <th>Acción</th>
          </tr>
        </thead>
        <tbody>
          {cargasFiltradas.map((carga) => (
            <tr
              key={carga.id}
              className={cargaIdActiva === carga.id ? 'tiktok-fila-activa' : undefined}
              onClick={() => abrirCarga(carga)}
              onKeyDown={(event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                  event.preventDefault()
                  abrirCarga(carga)
                }
              }}
              tabIndex={0}
              role="button"
              aria-pressed={cargaIdActiva === carga.id}
            >
              <td>{fechaCorta(carga.fechaCreacion)}</td>
              <td>{carga.descripcion}</td>
              <td>{carga.estado === 'INACTIVO' ? 'Inactivo' : 'Activo'}</td>
              <td>
                <ResumenCargaBlock resumen={resumenDe(carga)} />
              </td>
              <td>
                {writable && carga.estado !== 'INACTIVO' && puedeFuncionalidad('tiktok-videos:eliminar-carga') ? (
                  <button
                    type="button"
                    className="ghost"
                    disabled={busy}
                    onClick={(event) => {
                      event.stopPropagation()
                      void eliminarCarga(carga)
                    }}
                  >
                    Eliminar
                  </button>
                ) : (
                  <span className="tiktok-hint">—</span>
                )}
              </td>
            </tr>
          ))}
          {cargasFiltradas.length === 0 && (
            <tr>
              <td colSpan={5}>
                {cargas.length === 0
                  ? 'No hay cargas en esta edición.'
                  : 'Ninguna carga coincide con el filtro.'}
              </td>
            </tr>
          )}
        </tbody>
      </table>

      {!cargaActiva && cargasFiltradas.length > 0 && (
        <p className="tiktok-hint">Selecciona una carga para ver sus videos y operar.</p>
      )}

      {cargaActiva && (
        <div className="tiktok-detalle">
          <div className="tiktok-detalle-cabecera">
            <div>
              <h3>Detalle de la carga</h3>
              <p className="tiktok-detalle-meta">{fechaCorta(cargaActiva.fechaCreacion)}</p>
            </div>
            <div className="actions">
              {writable && puedeFuncionalidad('tiktok-videos:actualizar-estados') && (
                <button
                  type="button"
                  className="ghost"
                  disabled={busy || !oauth?.conectada}
                  onClick={() => void sincronizarEstados()}
                >
                  Actualizar estados TikTok
                </button>
              )}
              <button
                type="button"
                className="ghost"
                disabled={busy}
                onClick={() => {
                  setCargaIdActiva(null)
                  setDescripcionEdicion('')
                  setRuta('')
                  setSeleccion({})
                }}
              >
                Cerrar detalle
              </button>
            </div>
          </div>

          <ResumenCargaBlock resumen={resumenDe(cargaActiva)} />

          <label className="tiktok-detalle-descripcion">
            Descripción
            <input
              value={descripcionEdicion}
              disabled={!writable || busy}
              onChange={(event) => setDescripcionEdicion(event.target.value)}
              onBlur={() => {
                if (writable) {
                  void guardarDescripcionCarga()
                }
              }}
            />
          </label>

          <form className="filtros" onSubmit={escanear}>
            <label>
              Ruta de videos
              <input
                value={ruta}
                onChange={(event) => setRuta(event.target.value)}
                placeholder="/away-data/videos/por_pasar"
                disabled={!writable || busy}
              />
            </label>
            {writable && puedeFuncionalidad('tiktok-videos:escanear') && (
              <button type="submit" disabled={busy || !descripcionEdicion.trim()}>
                Escanear
              </button>
            )}
          </form>

          {writable && (puedeFuncionalidad('tiktok-videos:enviar') || puedeFuncionalidad('tiktok-videos:marcar-publicado')) && (
            <div className="actions">
              {puedeFuncionalidad('tiktok-videos:enviar') && (
              <button
                type="button"
                disabled={
                  busy ||
                  !oauth?.conectada ||
                  idsMarcados.length === 0 ||
                  trabajoEnvio?.estadoTrabajo === 'CORRIENDO'
                }
                onClick={() => void enviar()}
              >
                Enviar a borradores TikTok
              </button>
              )}
              {puedeFuncionalidad('tiktok-videos:marcar-publicado') && (
              <button type="button" className="ghost" disabled={busy} onClick={() => void marcarPublicado()}>
                Marcar publicado en TikTok
              </button>
              )}
            </div>
          )}

          {trabajoEnvio && (
            <div className="tiktok-envio-auto" role="status">
              <p>
                <strong>{etiquetaTrabajo(trabajoEnvio.estadoTrabajo)}</strong>
                {trabajoEnvio.mensaje ? <span className="down"> · {trabajoEnvio.mensaje}</span> : null}
              </p>
              {writable && (trabajoEnvio.estadoTrabajo === 'CORRIENDO' || trabajoEnvio.estadoTrabajo === 'PAUSADO') && (
                <div className="actions">
                  {trabajoEnvio.estadoTrabajo === 'CORRIENDO' ? (
                    puedeFuncionalidad('tiktok-videos:pausar') && (
                    <button type="button" className="ghost" disabled={busy} onClick={() => void pausarEnvio()}>
                      Pausar
                    </button>
                    )
                  ) : (
                    puedeFuncionalidad('tiktok-videos:reanudar') && (
                    <button type="button" disabled={busy || !oauth?.conectada} onClick={() => void reanudarEnvio()}>
                      Reanudar
                    </button>
                    )
                  )}
                  {puedeFuncionalidad('tiktok-videos:cancelar-envio') && (
                  <button type="button" className="ghost" disabled={busy} onClick={() => void cancelarEnvio()}>
                    Cancelar
                  </button>
                  )}
                </div>
              )}
            </div>
          )}

          {progresoTotal && (
            <div className="progreso tiktok-progreso-total">
              <p>
                {trabajoActivo ? 'Progreso' : 'Enviando'} {Math.min(progresoTotal.hecho, progresoTotal.total)} de{' '}
                {progresoTotal.total}
                {progresoTotal.nombre ? `: ${progresoTotal.nombre}` : ''}
              </p>
              <div
                className="progreso-pista"
                role="progressbar"
                aria-valuemin={0}
                aria-valuemax={progresoTotal.total}
                aria-valuenow={progresoTotal.hecho}
                aria-label="Avance total del envío"
              >
                <div
                  className="progreso-valor"
                  style={{
                    width: `${progresoTotal.total === 0 ? 0 : (progresoTotal.hecho / progresoTotal.total) * 100}%`,
                  }}
                />
              </div>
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
                    disabled={cargaActiva.videos.length === 0 || busy}
                  />
                </th>
                <th>Video</th>
                <th>Tamaño</th>
                <th>Estado app</th>
                <th>Estado TikTok</th>
                <th>Progreso</th>
                <th>Preview</th>
                <th>Acción</th>
              </tr>
            </thead>
            <tbody>
              {cargaActiva.videos.map((row) => {
                const progreso = progresoVideos[row.id]
                return (
                  <tr key={row.id}>
                    <td>
                      <input
                        type="checkbox"
                        checked={!!seleccion[row.id]}
                        disabled={busy}
                        onChange={(event) => setSeleccion({ ...seleccion, [row.id]: event.target.checked })}
                      />
                    </td>
                    <td>
                      <div>{row.nombreArchivo}</div>
                      {row.yaProcesadoAntes && <span className="down">Ya procesado</span>}
                      {row.mensajeError && <div className="down">{row.mensajeError}</div>}
                      {progreso?.fase === 'error' && progreso.mensaje && (
                        <div className="down">{progreso.mensaje}</div>
                      )}
                    </td>
                  <td>{bytesLabel(row.tamanoBytes)}</td>
                  <td>{etiquetaEstado(row.estadoTiktok)}</td>
                  <td>
                    {row.etiquetaEstadoRemoto || row.estadoRemotoTiktok ? (
                      <span className={claseEstadoRemoto(row.estadoRemotoTiktok)}>
                        {row.etiquetaEstadoRemoto ?? row.estadoRemotoTiktok}
                        {row.estadoRemotoTiktok === 'PUBLISH_COMPLETE' ? ' ✓' : ''}
                      </span>
                    ) : (
                      <span className="tiktok-hint">Sin enviar</span>
                    )}
                  </td>
                  <td className="tiktok-progreso-celda">
                      {!progreso ? (
                        '—'
                      ) : (
                        <div className="tiktok-progreso-video">
                          <span>
                            {progreso.fase === 'pendiente' && 'En cola'}
                            {progreso.fase === 'enviando' && 'Enviando…'}
                            {progreso.fase === 'ok' && 'Listo'}
                            {progreso.fase === 'error' && 'Error'}
                          </span>
                          <div
                            className={`progreso-pista${progreso.fase === 'enviando' ? ' tiktok-progreso-activo' : ''}`}
                            role="progressbar"
                            aria-valuemin={0}
                            aria-valuemax={100}
                            aria-valuenow={
                              progreso.fase === 'ok' || progreso.fase === 'error'
                                ? 100
                                : progreso.fase === 'enviando'
                                  ? 60
                                  : 0
                            }
                            aria-label={`Progreso de ${row.nombreArchivo}`}
                          >
                            <div
                              className={`progreso-valor${progreso.fase === 'error' ? ' tiktok-progreso-error' : ''}${
                                progreso.fase === 'enviando' ? ' tiktok-progreso-indeterminado' : ''
                              }`}
                              style={{
                                width:
                                  progreso.fase === 'ok' || progreso.fase === 'error'
                                    ? '100%'
                                    : progreso.fase === 'enviando'
                                      ? '60%'
                                      : '0%',
                              }}
                            />
                          </div>
                        </div>
                      )}
                    </td>
                    <td>
                      <video
                        className="tiktok-preview"
                        controls
                        preload="metadata"
                        src={`/api/tiktok/videos/${row.id}/preview`}
                      />
                    </td>
                    <td>
                      {writable && puedeFuncionalidad('tiktok-videos:eliminar-video') && (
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
                )
              })}
              {cargaActiva.videos.length === 0 && (
                <tr>
                  <td colSpan={8}>Sin videos. Escanea una carpeta en esta carga.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}

      {info && <p className="ok">{info}</p>}
      {error && <p className="down">{error}</p>}
    </section>
  )
}
