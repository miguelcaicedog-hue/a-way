import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import logoSistema from './assets/logo-sistema.png'
import './App.css'
import { api, fijarLigaSeleccionada } from './api'
import { fijarFuncionalidades, puedeFuncionalidad } from './funcionalidades'
import { FuncionalidadesRolesScreen } from './FuncionalidadesRoles'
import { ArbitrosScreen } from './Arbitros'
import { CategoryScreen, EditionScreen, LeagueScreen, PlayerScreen, TeamScreen } from './Catalog'
import { CalendarioScreen } from './Calendario'
import { ClasificacionScreen } from './Clasificacion'
import { CanchasScreen } from './Canchas'
import { FasesScreen } from './Fases'
import { GruposScreen } from './Grupos'
import { HorariosScreen } from './Horarios'
import { ResultadosScreen } from './Resultados'
import { GoleadoresScreen } from './Goleadores'
import { TablaScreen } from './Tabla'
import { InscripcionScreen } from './Inscripciones'
import { RefuerzoScreen } from './Refuerzos'
import { SancionesJugadorScreen } from './SancionesJugador'
import { SuspensionesScreen } from './Suspensiones'
import { SuspensionesJugadorScreen } from './SuspensionesJugador'
import { SancionesEquipoScreen } from './SancionesEquipo'
import { TarjetasCatalogoScreen } from './TarjetasCatalogo'
import { DesempateGoleadoresScreen } from './DesempateGoleadores'
import { DesempateEquiposScreen } from './DesempateEquipos'
import { PublicacionesScreen } from './Publicaciones'
import { TikTokVideosScreen } from './TikTokVideos'
import { CambioClaveScreen } from './CambioClave'
import { SegundoFactorScreen } from './SegundoFactor'
import { IconoMenu } from './IconoMenu'
import { MenuRolesScreen } from './MenuRoles'
import { UsuariosScreen } from './Usuarios'
import { PlanesSuscripcionScreen } from './PlanesSuscripcion'
import { ValidarSuscripcionesScreen } from './ValidarSuscripciones'
import { AlertaPagos } from './AlertaPagos'
import { PagoSuscripcionScreen } from './PagoSuscripcion'
import { SuscripcionPublica } from './SuscripcionPublica'
import { AppFooter } from './AppFooter'

type Membership = {
  leagueId: string
  leagueName: string
  role: string
}

type Profile = {
  username: string
  displayName: string
  master: boolean
  hasFoto?: boolean
  sessionTimeoutMinutes?: number
  memberships: Membership[]
  opciones?: string[]
  funcionalidades?: string[]
  claveTemporal?: boolean
  tieneLigaVigente?: boolean
}

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

function mensajeLogin(status: number, body: Record<string, unknown>): string {
  const error = typeof body.error === 'string' ? body.error.trim() : ''
  const message = typeof body.message === 'string' ? body.message.trim() : ''
  const genericoSpring = /^(Bad Request|Unauthorized|Forbidden|Not Found|Internal Server Error|Bad Gateway|Service Unavailable)$/i
  if (error && !genericoSpring.test(error)) {
    return error
  }
  if (message && !genericoSpring.test(message)) {
    return message
  }
  if (status === 400) {
    return 'Usuario y clave son obligatorios'
  }
  if (status === 401) {
    return 'Usuario o clave incorrectos'
  }
  if (status === 403) {
    return 'No tiene permiso para ingresar'
  }
  if (status === 404) {
    return 'El servicio de ingreso no está disponible'
  }
  if (status === 502 || status === 503 || status === 504) {
    return 'La API no está disponible'
  }
  if (status >= 500) {
    return 'Error interno de la API'
  }
  return `No se pudo iniciar sesión (${status})`
}

function mensajeSegundoFactor(status: number, body: Record<string, unknown>): string {
  const error = typeof body.error === 'string' ? body.error.trim() : ''
  const message = typeof body.message === 'string' ? body.message.trim() : ''
  const genericoSpring = /^(Bad Request|Unauthorized|Forbidden|Not Found|Internal Server Error|Bad Gateway|Service Unavailable)$/i
  if (error && !genericoSpring.test(error)) {
    return error
  }
  if (message && !genericoSpring.test(message)) {
    return message
  }
  if (status === 401) {
    return 'Código incorrecto'
  }
  if (status === 502 || status === 503 || status === 504) {
    return 'La API no está disponible'
  }
  if (status >= 500) {
    return 'Error interno de la API'
  }
  return `No se pudo validar el segundo factor (${status})`
}

function pideSegundoFactor(body: unknown): boolean {
  return typeof body === 'object' && body !== null && (body as { requiereSegundoFactor?: unknown }).requiereSegundoFactor === true
}

function desafioSegundoFactorVencido(mensaje: string) {
  return /venció|Demasiados intentos/i.test(mensaje)
}

const sections = [
  { id: 'inicio', label: 'Inicio', summary: 'Estado de la plataforma y la sesión activa.' },
  { id: 'ligas', label: 'Ligas', summary: 'Alta de ligas, vigencia y acceso. Solo el master crea ligas.' },
  { id: 'ediciones', label: 'Ediciones', summary: 'Temporadas de cada liga.' },
  { id: 'categorias', label: 'Categorías', summary: 'Categorías de una edición, tope de jugadores y criterios de desempate.' },
  { id: 'equipos', label: 'Equipos', summary: 'Clubes de la liga e inscripción a una categoría.' },
  { id: 'jugadores', label: 'Jugadores', summary: 'Ficha del plantel: cédula, nombre, alias, número de camisa, foto y rotación.' },
  { id: 'inscripciones', label: 'Inscripción equipo', summary: 'Carga del archivo de inscripciones y alta de equipos y jugadores por categoría.' },
  { id: 'refuerzos', label: 'Inscripción refuerzo', summary: 'Carga de refuerzos para añadir o reemplazar jugadores en equipos ya inscritos.' },
  { id: 'grupos', label: 'Grupos', summary: 'Grupos de cada categoría y asignación de equipos, a mano o automática.' },
  { id: 'fases', label: 'Fases', summary: 'Fase de grupos, ida y vuelta, y cruces de octavos a final por posición.' },
  { id: 'clasificacion', label: 'Clasificación', summary: 'Cuadro de los equipos clasificados según grupos, tabla y fases.' },
  { id: 'calendario', label: 'Calendario', summary: 'Jornadas, fechas, horarios, cancha y árbitro de cada partido.' },
  { id: 'horarios', label: 'Horarios', summary: 'Cancha y hora de los partidos. Filtra por categoría y fecha, y asigna turnos desde la hora y el intervalo que elijas.' },
  { id: 'resultados', label: 'Resultados', summary: 'Marcador de los partidos de una jornada.' },
  { id: 'goles', label: 'Goleadores', summary: 'Goleadores de una categoría al cierre de la fecha elegida, con el detalle por jornada.' },
  { id: 'tabla', label: 'Tabla', summary: 'Posiciones de una categoría al cierre de la fecha elegida: puntos, diferencia y goles.' },
  { id: 'arbitros', label: 'Árbitros', summary: 'Árbitros de la liga: cédula, nombre, teléfono, foto y contacto por WhatsApp.' },
  { id: 'canchas', label: 'Canchas', summary: 'Canchas de la liga, con búsqueda por descripción y estado.' },
  { id: 'catalogo-tarjetas', label: 'Tarjetas', summary: 'Tipos de tarjeta de la liga: color, costo y jornadas de suspensión.' },
  { id: 'sanciones-jugador', label: 'Multas económicas', summary: 'Sanciones de jugador de la liga: descripción, costo y estado.' },
  { id: 'suspensiones', label: 'Suspensiones', summary: 'Jornadas de suspensión por tarjeta roja, acumulación de amarillas o rojas, y falta grave.' },
  { id: 'suspensiones-jugador', label: 'Suspender jugador', summary: 'Suspensiones pendientes de cada jugador y altas o bajas manuales.' },
  { id: 'sanciones-equipo', label: 'Sanciones a equipos', summary: 'Sanciones de puntos y goles de un equipo, con el motivo y la fecha en que se impusieron.' },
  { id: 'desempate-goleadores', label: 'Desempate goleadores', summary: 'Orden de los criterios de desempate de la tabla de goleadores de la edición.' },
  { id: 'desempate-equipos', label: 'Desempate equipos', summary: 'Orden de los criterios de desempate de la tabla de posiciones de cada grupo.' },
  { id: 'publicaciones', label: 'Gráficos', summary: 'Estilo del gráfico de la liga y descarga de goleadores, resultados, horarios y tabla de posiciones.' },
  { id: 'tiktok-videos', label: 'Videos TikTok', summary: 'Escanea una carpeta, estampa el logo y envía videos a borradores de TikTok.' },
  { id: 'usuarios', label: 'Usuario', summary: 'Usuarios del sistema: estado, rol de la liga y foto.' },
  { id: 'planes-suscripcion', label: 'Planes', summary: 'Catálogo de planes de suscripción: nombre, periodo de vigencia y precio. Solo el master.' },
  { id: 'validar-suscripciones', label: 'Validar suscripciones', summary: 'Suscripciones confirmadas: ver el recibo, validarlo y ampliar la vigencia de la liga. Solo el master.' },
  { id: 'pago-suscripcion', label: 'Nuevo pago', summary: 'Registra un nuevo pago de la suscripción de tu liga. El recibo queda pendiente de validación.' },
  { id: 'menu-roles', label: 'Menú Roles', summary: 'Opciones del menú habilitadas para cada rol.' },
  { id: 'funcionalidades-roles', label: 'Funcionalidades por rol', summary: 'Acciones de cada opción de menú habilitadas para cada rol.' },
  { id: 'cambio-clave', label: 'Cambio de clave', summary: 'Cambia la clave de la sesión comprobando la actual y la complejidad exigida.' },
  { id: 'segundo-factor', label: 'Segundo factor', summary: 'Activa o desactiva Google Authenticator y administra los códigos de respaldo.' },
] as const

type SectionId = (typeof sections)[number]['id']

type MenuNodo = SectionId | { label: string; ids: readonly SectionId[] }

const menuGroups: { label: string; ids: readonly MenuNodo[] }[] = [
  { label: 'Inicio', ids: ['inicio'] },
  { label: 'Competencia', ids: ['ligas', 'ediciones', 'categorias'] },
  { label: 'Inscripción', ids: ['inscripciones', 'refuerzos'] },
  { label: 'Club', ids: ['equipos', 'jugadores'] },
  { label: 'Fixture', ids: ['grupos', 'fases', 'clasificacion', 'calendario', 'horarios'] },
  { label: 'Jornada', ids: ['resultados', 'goles', 'tabla', 'suspensiones-jugador', 'sanciones-equipo'] },
  { label: 'Administración', ids: [{ label: 'General', ids: ['canchas', 'arbitros'] }, { label: 'Disciplina', ids: ['sanciones-jugador', 'catalogo-tarjetas', 'suspensiones'] }, { label: 'Criterio de desempate', ids: ['desempate-goleadores', 'desempate-equipos'] }, { label: 'Publicaciones', ids: ['publicaciones', 'tiktok-videos'] }] },
  { label: 'Suscripción', ids: ['planes-suscripcion', 'validar-suscripciones', 'pago-suscripcion'] },
  { label: 'Seguridad', ids: ['usuarios', 'menu-roles', 'funcionalidades-roles', 'cambio-clave', 'segundo-factor'] },
]

const ACCESOS_INICIALES: SectionId[] = ['resultados', 'horarios', 'tabla', 'goles', 'calendario']

function claveUso(usuario: string) {
  return `away-menu-uso:${usuario}`
}

function leerUso(usuario: string) {
  try {
    const texto = localStorage.getItem(claveUso(usuario))
    if (!texto) return {}
    const valor = JSON.parse(texto) as Record<string, unknown>
    const uso: Partial<Record<SectionId, number>> = {}
    for (const seccion of sections) {
      const cantidad = valor[seccion.id]
      if (typeof cantidad === 'number' && cantidad > 0) {
        uso[seccion.id] = cantidad
      }
    }
    return uso
  } catch {
    return {}
  }
}

function sumarUso(usuario: string, id: SectionId) {
  const uso = leerUso(usuario)
  uso[id] = (uso[id] ?? 0) + 1
  localStorage.setItem(claveUso(usuario), JSON.stringify(uso))
}

function accesosUsados(usuario: string, permitida: (id: SectionId) => boolean) {
  const uso = leerUso(usuario)
  const visibles = sections.filter((item) => item.id !== 'inicio' && permitida(item.id))
  const ordenMenu = new Map(visibles.map((item, indice) => [item.id, indice]))
  const visitadas = visibles
    .filter((item) => (uso[item.id] ?? 0) > 0)
    .sort((izquierda, derecha) => {
      const diferencia = (uso[derecha.id] ?? 0) - (uso[izquierda.id] ?? 0)
      if (diferencia !== 0) return diferencia
      return (ordenMenu.get(izquierda.id) ?? 0) - (ordenMenu.get(derecha.id) ?? 0)
    })
  const elegidas = [...visitadas]
  for (const id of ACCESOS_INICIALES) {
    if (elegidas.length >= 5) break
    const item = visibles.find((seccion) => seccion.id === id)
    if (item && !elegidas.some((seccion) => seccion.id === item.id)) {
      elegidas.push(item)
    }
  }
  return elegidas.slice(0, 5)
}

function FotoSesion({ hasFoto, onActualizada }: { hasFoto?: boolean; onActualizada: (profile: Profile) => void }) {
  const [falla, setFalla] = useState(false)
  const [abierta, setAbierta] = useState(false)
  const [marca, setMarca] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const caja = useRef<HTMLSpanElement>(null)
  const archivo = useRef<HTMLInputElement>(null)

  useEffect(() => {
    if (!abierta) return
    function cerrar(event: MouseEvent) {
      if (!caja.current?.contains(event.target as Node)) {
        setAbierta(false)
      }
    }
    document.addEventListener('mousedown', cerrar)
    return () => document.removeEventListener('mousedown', cerrar)
  }, [abierta])

  async function onFoto(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (file.size > 1_500_000) {
      setError('La foto debe pesar menos de 1.5 MB')
      setAbierta(true)
      return
    }
    const dataUrl = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '')
      reader.onerror = () => reject(new Error('La foto no se pudo leer'))
      reader.readAsDataURL(file)
    })
    const declared = (file.type || dataUrl.slice(5, dataUrl.indexOf(';')) || '').toLowerCase()
    const type = declared === 'image/jpg' || declared === 'image/pjpeg' ? 'image/jpeg' : declared
    try {
      onActualizada(await api<Profile>('/api/auth/foto', {
        method: 'POST',
        body: JSON.stringify({ fotoBase64: dataUrl, fotoContentType: type }),
      }))
      setFalla(false)
      setMarca((value) => value + 1)
      setError(null)
      setAbierta(false)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar la foto')
      setAbierta(true)
    }
  }

  return (
    <span className={abierta ? 'session-foto-caja abierta' : 'session-foto-caja'} ref={caja}>
      <button
        type="button"
        className="session-foto-boton"
        aria-label="Foto de usuario"
        aria-expanded={abierta}
        onClick={() => setAbierta((value) => !value)}
      >
        {!hasFoto || falla
          ? <span className="session-foto vacio" aria-hidden="true" />
          : <img className="session-foto" alt="" src={`/api/auth/foto?v=${marca}`} onError={() => setFalla(true)} />}
      </button>
      {abierta && (
        <span className="session-foto-opciones">
          {puedeFuncionalidad('inicio:cambiar-foto') && (
            <button type="button" onClick={() => archivo.current?.click()}>Cambiar foto</button>
          )}
          {error && <span className="session-foto-error">{error}</span>}
        </span>
      )}
      <input
        ref={archivo}
        type="file"
        accept="image/jpeg,image/png,image/webp,image/gif"
        hidden
        onChange={(event) => { void onFoto(event) }}
      />
    </span>
  )
}


function reloj(ahora: Date) {
  return ahora.toLocaleString('es-EC', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
}

function App() {
  const [profile, setProfile] = useState<Profile | null>(null)
  const [checkingSession, setCheckingSession] = useState(true)
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [loginError, setLoginError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [olvide, setOlvide] = useState(false)
  const [suscripcion, setSuscripcion] = useState(false)
  const [identificador, setIdentificador] = useState('')
  const [olvideMensaje, setOlvideMensaje] = useState<string | null>(null)
  const [claveTemporalLista, setClaveTemporalLista] = useState(false)
  const [claveTemporalIngreso, setClaveTemporalIngreso] = useState('')
  const [pendienteSegundoFactor, setPendienteSegundoFactor] = useState(false)
  const [codigoSegundoFactor, setCodigoSegundoFactor] = useState('')
  const [respaldoSegundoFactor, setRespaldoSegundoFactor] = useState(false)
  const [section, setSection] = useState<SectionId>('inicio')
  const [equipoJugadores, setEquipoJugadores] = useState<{ categoryId: string; teamId: string } | null>(null)
  const [openMenu, setOpenMenu] = useState<string | null>(null)
  const [openSubmenu, setOpenSubmenu] = useState<string | null>(null)
  const [leagues, setLeagues] = useState<{ id: string; name: string; hasLogo: boolean; active: boolean }[]>([])
  const [editions, setEditions] = useState<{ id: string; name: string }[]>([])
  const [leagueId, setLeagueId] = useState('')
  const [editionId, setEditionId] = useState('')
  const [scopeVersion, setScopeVersion] = useState(0)
  const [ahora, setAhora] = useState(() => new Date())
  const [ligaOpciones, setLigaOpciones] = useState('')
  const [pagoVencido, setPagoVencido] = useState(false)
  const [suscripcionAlerta, setSuscripcionAlerta] = useState('')
  const [alertaVersion, setAlertaVersion] = useState(0)

  function abrirSeccion(id: SectionId, equipo?: { categoryId: string; teamId: string }) {
    if (id === 'jugadores') {
      setEquipoJugadores(equipo ?? null)
    }
    if (id !== 'inicio' && profile) {
      sumarUso(profile.username, id)
    }
    setSection(id)
    setOpenMenu(null)
    setOpenSubmenu(null)
  }

  function refreshScope(next?: { leagueId?: string; editionId?: string }) {
    if (next?.leagueId) {
      setLeagueId(next.leagueId)
    }
    if (next?.editionId) {
      setEditionId(next.editionId)
    }
    setScopeVersion((value) => value + 1)
  }

  useEffect(() => {
    let cancelled = false
    fetch(`${apiBase}/api/auth/me`, { credentials: 'include' })
      .then(async (response) => {
        if (!response.ok) {
          return null
        }
        return (await response.json()) as Profile
      })
      .then((body) => {
        if (!cancelled) {
          setProfile(body)
          setCheckingSession(false)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setCheckingSession(false)
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (!profile || profile.claveTemporal || (!profile.master && profile.tieneLigaVigente === false)) {
      return
    }
    let cancelled = false
    api<{ id: string; name: string; hasLogo: boolean; active: boolean }[]>('/api/leagues')
      .then((items) => {
        if (cancelled) {
          return
        }
        const activas = items.filter((item) => item.active)
        setLeagues(activas)
        setLeagueId((current) => {
          const visible = (id: string) => activas.some((item) => item.id === id)
          if (current && visible(current)) {
            return current
          }
          return activas[0]?.id ?? ''
        })
      })
      .catch(() => {
        if (!cancelled) {
          setLeagues([])
        }
      })
    return () => {
      cancelled = true
    }
  }, [profile, scopeVersion])

  useEffect(() => {
    if (!leagueId) {
      setEditions([])
      setEditionId('')
      return
    }
    let cancelled = false
    api<{ id: string; name: string }[]>(`/api/editions?leagueId=${leagueId}`)
      .then((items) => {
        if (cancelled) {
          return
        }
        setEditions(items)
        setEditionId((current) => (current && items.some((item) => item.id === current) ? current : items[0]?.id ?? ''))
      })
      .catch(() => {
        if (!cancelled) {
          setEditions([])
          setEditionId('')
        }
      })
    return () => {
      cancelled = true
    }
  }, [leagueId, scopeVersion])

  useEffect(() => {
    fijarLigaSeleccionada(leagueId)
  }, [leagueId])

  useEffect(() => {
    if (!profile || profile.claveTemporal || (!profile.master && profile.tieneLigaVigente === false && !pagoVencido) || !leagueId) {
      return
    }
    if (profile.master) {
      fijarFuncionalidades(true)
      setLigaOpciones(leagueId)
      return
    }
    let cancelled = false
    Promise.all([
      api<string[]>(`/api/menu-roles/opciones?leagueId=${leagueId}`),
      api<string[]>(`/api/funcionalidades-roles/mias?leagueId=${leagueId}`),
    ])
      .then(([opciones, funcionalidades]) => {
        if (cancelled) {
          return
        }
        fijarFuncionalidades(false, funcionalidades)
        setProfile((actual) => (actual ? { ...actual, opciones, funcionalidades } : actual))
        setLigaOpciones(leagueId)
      })
      .catch(() => {
        if (!cancelled) {
          fijarFuncionalidades(false, [])
          setProfile((actual) => (actual ? { ...actual, opciones: [], funcionalidades: [] } : actual))
          setLigaOpciones(leagueId)
        }
      })
    return () => {
      cancelled = true
    }
  }, [leagueId, profile?.username, profile?.master, pagoVencido])

  useEffect(() => {
    if (!profile || profile.master || !leagueId || ligaOpciones !== leagueId || section === 'inicio') {
      return
    }
    if (section === 'usuarios' || section === 'planes-suscripcion' || section === 'validar-suscripciones' || section === 'menu-roles' || section === 'funcionalidades-roles') {
      return
    }
    if (!(profile.opciones ?? []).includes(section)) {
      setSection('inicio')
    }
  }, [profile, leagueId, ligaOpciones, section])

  async function onLogin(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/login`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password }),
      })
      if (!response.ok) {
        const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
        setLoginError(mensajeLogin(response.status, body))
        return
      }
      const body = await response.json() as Profile | { requiereSegundoFactor?: boolean }
      if (pideSegundoFactor(body)) {
        setPendienteSegundoFactor(true)
        setCodigoSegundoFactor('')
        setRespaldoSegundoFactor(false)
        setPassword('')
        return
      }
      setProfile(body as Profile)
      setPassword('')
      setOlvide(false)
      setSuscripcion(false)
      setOlvideMensaje(null)
      setClaveTemporalLista(false)
      setClaveTemporalIngreso('')
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  function aplicarPerfilIngreso(siguiente: Profile) {
    setProfile(siguiente)
    setPassword('')
    setOlvide(false)
    setSuscripcion(false)
    setOlvideMensaje(null)
    setClaveTemporalLista(false)
    setClaveTemporalIngreso('')
    setPendienteSegundoFactor(false)
    setCodigoSegundoFactor('')
    setRespaldoSegundoFactor(false)
  }

  async function onSegundoFactor(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/segundo-factor`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ codigo: codigoSegundoFactor }),
      })
      const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
      if (!response.ok) {
        const mensaje = mensajeSegundoFactor(response.status, body)
        setLoginError(mensaje)
        if (desafioSegundoFactorVencido(mensaje)) {
          setPendienteSegundoFactor(false)
          setCodigoSegundoFactor('')
          setRespaldoSegundoFactor(false)
        }
        return
      }
      aplicarPerfilIngreso(body as unknown as Profile)
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  async function volverDesdeSegundoFactor() {
    setSubmitting(true)
    try {
      await fetch(`${apiBase}/api/auth/cancelar-segundo-factor`, {
        method: 'POST',
        credentials: 'include',
      })
    } catch {
      setCodigoSegundoFactor('')
    } finally {
      setPendienteSegundoFactor(false)
      setCodigoSegundoFactor('')
      setRespaldoSegundoFactor(false)
      setLoginError(null)
      setSubmitting(false)
    }
  }

  useEffect(() => {
    const relojId = window.setInterval(() => setAhora(new Date()), 1000)
    return () => window.clearInterval(relojId)
  }, [])

  useEffect(() => {
    if (!profile) return
    const minutos = profile.sessionTimeoutMinutes && profile.sessionTimeoutMinutes > 0
      ? profile.sessionTimeoutMinutes
      : 45
    const limite = minutos * 60 * 1000
    let timer = window.setTimeout(expirar, limite)
    function reiniciar() {
      window.clearTimeout(timer)
      timer = window.setTimeout(expirar, limite)
    }
    async function expirar() {
      await fetch(`${apiBase}/api/auth/logout`, { method: 'POST', credentials: 'include' })
      setProfile(null)
    }
    const eventos = ['pointerdown', 'keydown', 'mousemove', 'scroll', 'touchstart'] as const
    eventos.forEach((evento) => window.addEventListener(evento, reiniciar, { passive: true }))
    window.addEventListener('away-actividad', reiniciar)
    window.addEventListener('away-sesion-expirada', expirar)
    return () => {
      window.clearTimeout(timer)
      eventos.forEach((evento) => window.removeEventListener(evento, reiniciar))
      window.removeEventListener('away-actividad', reiniciar)
      window.removeEventListener('away-sesion-expirada', expirar)
    }
  }, [profile])

  async function onLogout() {
    await fetch(`${apiBase}/api/auth/logout`, { method: 'POST', credentials: 'include' })
    fijarFuncionalidades(false, [])
    setPendienteSegundoFactor(false)
    setCodigoSegundoFactor('')
    setRespaldoSegundoFactor(false)
    setPagoVencido(false)
    setProfile(null)
  }

  async function enviarClaveTemporal() {
    setSubmitting(true)
    setOlvideMensaje(null)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/olvide-clave`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ identificador: identificador.trim() }),
      })
      const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
      const mensaje = typeof body.mensaje === 'string'
        ? body.mensaje
        : 'Si la cuenta existe, enviamos una clave temporal al correo registrado.'
      setOlvideMensaje(mensaje)
      if (response.ok) {
        setClaveTemporalLista(true)
      }
    } catch {
      setOlvideMensaje('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  async function onOlvide(event: FormEvent) {
    event.preventDefault()
    await enviarClaveTemporal()
  }

  async function onIngresoTemporal(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/login`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: identificador.trim(), password: claveTemporalIngreso }),
      })
      if (!response.ok) {
        const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
        setLoginError(mensajeLogin(response.status, body))
        return
      }
      const body = await response.json() as Profile | { requiereSegundoFactor?: boolean }
      if (pideSegundoFactor(body)) {
        setPendienteSegundoFactor(true)
        setCodigoSegundoFactor('')
        setRespaldoSegundoFactor(false)
        setClaveTemporalIngreso('')
        return
      }
      aplicarPerfilIngreso(body as Profile)
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  function volverAlIngreso() {
    setOlvide(false)
    setSuscripcion(false)
    setOlvideMensaje(null)
    setClaveTemporalLista(false)
    setClaveTemporalIngreso('')
    setPendienteSegundoFactor(false)
    setCodigoSegundoFactor('')
    setRespaldoSegundoFactor(false)
    setLoginError(null)
  }

  async function onClaveCambiada() {
    const response = await fetch(`${apiBase}/api/auth/me`, { credentials: 'include' })
    if (!response.ok) {
      setProfile(null)
      return
    }
    setProfile((await response.json()) as Profile)
  }

  useEffect(() => {
    if (!profile || profile.claveTemporal || profile.master || profile.tieneLigaVigente !== false || pagoVencido) {
      return
    }
    const timer = window.setTimeout(() => {
      void fetch(`${apiBase}/api/auth/logout`, { method: 'POST', credentials: 'include' })
      fijarFuncionalidades(false, [])
      setProfile(null)
    }, 5000)
    return () => window.clearTimeout(timer)
  }, [profile, pagoVencido])

  if (checkingSession) {
    return (
      <div className="login-screen">
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          <p>Comprobando la sesión…</p>
        </main>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  if (!profile) {
    return (
      <div className={suscripcion ? 'login-screen suscripcion' : 'login-screen'}>
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          {!suscripcion && <p>Ingreso a la administración</p>}
          {pendienteSegundoFactor ? (
            <form onSubmit={onSegundoFactor}>
              <p>
                {respaldoSegundoFactor
                  ? 'Ingresa un código de respaldo.'
                  : 'Ingresa el código de 6 dígitos de Google Authenticator.'}
              </p>
              <label>
                {respaldoSegundoFactor ? 'Código de respaldo' : 'Código'}
                <input
                  name="codigoSegundoFactor"
                  inputMode={respaldoSegundoFactor ? 'text' : 'numeric'}
                  autoComplete={respaldoSegundoFactor ? 'off' : 'one-time-code'}
                  value={codigoSegundoFactor}
                  onChange={(event) => setCodigoSegundoFactor(event.target.value)}
                />
              </label>
              {loginError && <p className="down">{loginError}</p>}
              <button type="submit" disabled={submitting || codigoSegundoFactor.trim() === ''}>
                Continuar
              </button>
              <button
                type="button"
                className="ghost"
                onClick={() => {
                  setRespaldoSegundoFactor((valor) => !valor)
                  setCodigoSegundoFactor('')
                  setLoginError(null)
                }}
              >
                {respaldoSegundoFactor ? 'Usar código de Google Authenticator' : 'Usar un código de respaldo'}
              </button>
              <button type="button" className="ghost" disabled={submitting} onClick={() => { void volverDesdeSegundoFactor() }}>
                Volver
              </button>
            </form>
          ) : suscripcion ? (
            <SuscripcionPublica onVolver={volverAlIngreso} />
          ) : olvide ? (
            <form onSubmit={claveTemporalLista ? onIngresoTemporal : onOlvide}>
              <label>
                Usuario o correo
                <input
                  name="identificador"
                  autoComplete="username"
                  value={identificador}
                  onChange={(event) => setIdentificador(event.target.value)}
                />
              </label>
              {olvideMensaje && <p className="ok">{olvideMensaje}</p>}
              {claveTemporalLista && (
                <label>
                  Clave temporal
                  <input
                    name="claveTemporal"
                    type="password"
                    autoComplete="one-time-code"
                    value={claveTemporalIngreso}
                    onChange={(event) => setClaveTemporalIngreso(event.target.value)}
                  />
                </label>
              )}
              {loginError && claveTemporalLista && <p className="down">{loginError}</p>}
              {!claveTemporalLista && (
                <button type="submit" disabled={submitting || identificador.trim() === ''}>
                  Enviar clave temporal
                </button>
              )}
              {claveTemporalLista && (
                <>
                  <button
                    type="button"
                    className="ghost"
                    disabled={submitting || identificador.trim() === ''}
                    onClick={() => { void enviarClaveTemporal() }}
                  >
                    Enviar clave temporal
                  </button>
                  <button type="submit" disabled={submitting || identificador.trim() === '' || claveTemporalIngreso === ''}>
                    Ingresar
                  </button>
                </>
              )}
              <button type="button" className="ghost" onClick={volverAlIngreso}>
                Volver al ingreso
              </button>
            </form>
          ) : (
            <form onSubmit={onLogin}>
              <label>
                Usuario o correo
                <input
                  name="username"
                  autoComplete="username"
                  value={username}
                  onChange={(event) => setUsername(event.target.value)}
                />
              </label>
              <label>
                Clave
                <input
                  name="password"
                  type="password"
                  autoComplete="current-password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                />
              </label>
              {loginError && <p className="down">{loginError}</p>}
              <button type="submit" disabled={submitting}>
                Entrar
              </button>
              <button type="button" className="ghost" onClick={() => { setOlvide(true); setLoginError(null) }}>
                Olvidé mi clave
              </button>
              <button type="button" className="ghost" onClick={() => { setSuscripcion(true); setLoginError(null) }}>
                Suscripción
              </button>
            </form>
          )}
        </main>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  if (profile.claveTemporal) {
    return (
      <div className="login-screen">
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          <CambioClaveScreen obligatorio onCambiada={onClaveCambiada} />
          <button type="button" className="ghost" onClick={onLogout}>Salir</button>
        </main>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  if (!profile.master && profile.tieneLigaVigente === false) {
    const administrativo = profile.memberships.some((item) => item.role === 'ADMINISTRATIVO')
    if (administrativo && pagoVencido) {
      return (
        <div className="login-screen">
          <main>
            <div className="login-logo">
              <img src={logoSistema} alt="A-WAY" />
            </div>
            <h1>Nuevo pago</h1>
            <PagoSuscripcionScreen onSalir={() => void onLogout()} />
          </main>
          <AppFooter className="login-pie" />
        </div>
      )
    }
    return (
      <div className="login-screen">
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          <p>No tienes una liga asignada o vigente. Debes comunicarte con el administrador.</p>
          {administrativo && (
            <button
              type="button"
              onClick={() => {
                const liga = profile.memberships.find((item) => item.role === 'ADMINISTRATIVO')?.leagueId
                if (liga) {
                  setLeagueId(liga)
                  fijarLigaSeleccionada(liga)
                }
                setPagoVencido(true)
              }}
            >
              Realizar nuevo pago
            </button>
          )}
        </main>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  const current = sections.find((item) => item.id === section) ?? sections[0]

  return (
    <div className="app">
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <img src={logoSistema} alt="A-WAY" />
        </div>
        <nav aria-label="Principal">
          {menuGroups.map((group) => {
            const opcionVisible = (id: SectionId) => {
              if (id === 'usuarios' || id === 'planes-suscripcion' || id === 'validar-suscripciones' || id === 'menu-roles' || id === 'funcionalidades-roles') {
                return profile.master
              }
              if (id === 'pago-suscripcion') {
                return !profile.master && (profile.opciones ?? []).includes(id)
              }
              if (profile.master) {
                return true
              }
              return (profile.opciones ?? []).includes(id)
            }
            const seccionesDe = (id: SectionId) => {
              const item = sections.find((sectionItem) => sectionItem.id === id)
              if (!item || !opcionVisible(item.id)) {
                return []
              }
              return [item]
            }
            const items = group.ids.flatMap((nodo) => typeof nodo === 'string' ? seccionesDe(nodo) : nodo.ids.flatMap(seccionesDe))
            if (items.length === 0) {
              return null
            }
            if (items.length === 1 && items[0].id === 'inicio') {
              return (
                <button
                  key={group.label}
                  type="button"
                  aria-current={section === 'inicio' ? 'page' : undefined}
                  onClick={() => setSection('inicio')}
                >
                  <IconoMenu nombre="Inicio" />
                  Inicio
                </button>
              )
            }
            const active = items.some((item) => item.id === section)
            return (
              <div
                key={group.label}
                className={openMenu === group.label ? 'menu-group is-open' : 'menu-group'}
              >
                <button
                  type="button"
                  className={active ? 'is-current' : undefined}
                  aria-expanded={openMenu === group.label}
                  aria-haspopup="true"
                  onClick={() => {
                    const abrir = openMenu !== group.label
                    setOpenMenu(abrir ? group.label : null)
                    setOpenSubmenu(null)
                  }}
                >
                  <IconoMenu nombre={group.label} />
                  {group.label}
                </button>
                <div className="menu-tree" role="group" aria-label={group.label}>
                  {group.ids.map((nodo) => {
                    if (typeof nodo === 'string') {
                      const item = seccionesDe(nodo)[0]
                      if (!item) {
                        return null
                      }
                      return (
                        <button
                          key={item.id}
                          type="button"
                          aria-current={item.id === section ? 'page' : undefined}
                          onClick={() => abrirSeccion(item.id)}
                        >
                          <IconoMenu nombre={item.label} />
                          {item.label}
                        </button>
                      )
                    }
                    const hijos = nodo.ids.flatMap(seccionesDe)
                    if (hijos.length === 0) {
                      return null
                    }
                    const submenuAbierto = openSubmenu === nodo.label
                    const submenuActivo = hijos.some((item) => item.id === section)
                    return (
                      <div
                        key={nodo.label}
                        className={submenuAbierto ? 'menu-group is-open' : 'menu-group'}
                      >
                        <button
                          type="button"
                          className={submenuActivo ? 'is-current' : undefined}
                          aria-expanded={submenuAbierto}
                          aria-haspopup="true"
                          onClick={() => {
                            setOpenSubmenu(submenuAbierto ? null : nodo.label)
                          }}
                        >
                          <IconoMenu nombre={nodo.label} />
                          {nodo.label}
                        </button>
                        <div className="menu-tree" role="group" aria-label={nodo.label}>
                          {hijos.map((item) => (
                            <button
                              key={item.id}
                              type="button"
                              aria-current={item.id === section ? 'page' : undefined}
                              onClick={() => abrirSeccion(item.id)}
                            >
                              <IconoMenu nombre={item.label} />
                              {item.label}
                            </button>
                          ))}
                        </div>
                      </div>
                    )
                  })}
                </div>
              </div>
            )
          })}
        </nav>
      </aside>
      <div className="content">
        <header className="topbar">
          <div className="session">
          <label>
            Liga
            <span className="combo-medida">
              <select
                value={leagueId}
                disabled={leagues.length === 0}
                onChange={(event) => setLeagueId(event.target.value)}
              >
                {leagues.map((league) => (
                  <option key={league.id} value={league.id}>{league.name}</option>
                ))}
              </select>
              <span aria-hidden="true">{leagues.reduce((mayor, league) => league.name.length > mayor.length ? league.name : mayor, 'Liga')}</span>
            </span>
            {leagues.some((league) => league.id === leagueId && league.hasLogo) && (
              <img className="league-logo" alt="" src={`/api/leagues/${leagueId}/logo?v=${scopeVersion}`} />
            )}
          </label>
          <label>
            Edición
            <span className="combo-medida">
              <select value={editionId} onChange={(event) => setEditionId(event.target.value)}>
                {editions.map((edition) => (
                  <option key={edition.id} value={edition.id}>{edition.name}</option>
                ))}
              </select>
              <span aria-hidden="true">{editions.reduce((mayor, edition) => edition.name.length > mayor.length ? edition.name : mayor, 'Edición')}</span>
            </span>
          </label>
          <span className="reloj">{reloj(ahora)}</span>
          {profile.master && (
            <AlertaPagos
              recarga={alertaVersion}
              onAbrir={(idSuscripcion) => {
                setSuscripcionAlerta(idSuscripcion)
                abrirSeccion('validar-suscripciones')
              }}
            />
          )}
          <span className="session-usuario">
            <FotoSesion
              hasFoto={profile.hasFoto}
              onActualizada={(siguiente) => setProfile((actual) => (actual ? { ...siguiente, opciones: actual.opciones, funcionalidades: actual.funcionalidades } : siguiente))}
            />
            {profile.displayName}
          </span>
          <button type="button" onClick={onLogout}>
            Salir
          </button>
          </div>
        </header>
        <main className={`workspace${section === 'ligas' || section === 'ediciones' || section === 'categorias' || section === 'calendario' || section === 'horarios' || section === 'resultados' || section === 'goles' || section === 'tabla' || section === 'suspensiones' || section === 'usuarios' || section === 'menu-roles' || section === 'funcionalidades-roles' || section === 'cambio-clave' || section === 'segundo-factor' ? ' estrecho' : ''}${section === 'inicio' ? ' inicio' : ''}${section === 'resultados' ? ' resultados' : ''}${section === 'usuarios' ? ' usuarios' : ''}`}>
        <h1>
          <IconoMenu nombre={current.label} />
          {current.label}
        </h1>
        {section !== 'inicio' && <p>{current.summary}</p>}
        {section === 'inicio' && (
          <>
            <p className="accesos-titulo"><span aria-hidden="true">★</span> Accesos directos</p>
            <div className="accesos-inicio">
            {accesosUsados(profile.username, (id) => {
              if (id === 'usuarios' || id === 'planes-suscripcion' || id === 'validar-suscripciones' || id === 'menu-roles' || id === 'funcionalidades-roles') {
                return profile.master
              }
              if (id === 'pago-suscripcion') {
                return !profile.master && (profile.opciones ?? []).includes(id)
              }
              if (profile.master) {
                return true
              }
              return (profile.opciones ?? []).includes(id)
            }).map((item) => (
              <button key={item.id} type="button" onClick={() => abrirSeccion(item.id)}>
                <IconoMenu nombre={item.label} />
                <span>{item.label}</span>
              </button>
            ))}
            </div>
          </>
        )}
        {section === 'ligas' && <LeagueScreen profile={profile} leagueId={leagueId} onScopeChange={refreshScope} />}
        {section === 'ediciones' && <EditionScreen profile={profile} leagueId={leagueId} onScopeChange={refreshScope} />}
        {section === 'categorias' && <CategoryScreen profile={profile} editionId={editionId} />}
        {section === 'equipos' && <TeamScreen profile={profile} leagueId={leagueId} editionId={editionId} />}
        {section === 'jugadores' && (
          <PlayerScreen
            key={`${leagueId}-${editionId}-${equipoJugadores?.categoryId ?? ''}-${equipoJugadores?.teamId ?? ''}`}
            profile={profile}
            leagueId={leagueId}
            editionId={editionId}
            equipoInicial={equipoJugadores}
          />
        )}
        {section === 'inscripciones' && (
          <InscripcionScreen key={`${leagueId}-${editionId}`} profile={profile} leagueId={leagueId} editionId={editionId} />
        )}
        {section === 'refuerzos' && (
          <RefuerzoScreen
            key={`${leagueId}-${editionId}`}
            profile={profile}
            leagueId={leagueId}
            editionId={editionId}
            onAbrirPlantel={(equipo) => abrirSeccion('jugadores', equipo)}
          />
        )}
        {section === 'grupos' && <GruposScreen profile={profile} editionId={editionId} />}
        {section === 'fases' && <FasesScreen profile={profile} editionId={editionId} />}
        {section === 'clasificacion' && (
          <ClasificacionScreen
            key={editionId}
            editionId={editionId}
            leagueId={leagueId}
            leagueName={leagues.find((league) => league.id === leagueId)?.name ?? ''}
            hasLogo={leagues.some((league) => league.id === leagueId && league.hasLogo)}
            editionName={editions.find((edition) => edition.id === editionId)?.name ?? ''}
            logoVersion={scopeVersion}
          />
        )}
        {section === 'calendario' && (
          <CalendarioScreen
            profile={profile}
            editionId={editionId}
            editionName={editions.find((edition) => edition.id === editionId)?.name ?? ''}
          />
        )}
        {section === 'horarios' && <HorariosScreen profile={profile} editionId={editionId} leagueId={leagueId} />}
        {section === 'resultados' && <ResultadosScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'goles' && <GoleadoresScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'tabla' && <TablaScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'arbitros' && <ArbitrosScreen profile={profile} leagueId={leagueId} />}
        {section === 'catalogo-tarjetas' && <TarjetasCatalogoScreen profile={profile} leagueId={leagueId} />}
        {section === 'sanciones-jugador' && <SancionesJugadorScreen profile={profile} leagueId={leagueId} />}
        {section === 'suspensiones' && <SuspensionesScreen key={leagueId} profile={profile} leagueId={leagueId} />}
        {section === 'suspensiones-jugador' && <SuspensionesJugadorScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'sanciones-equipo' && <SancionesEquipoScreen key={editionId} editionId={editionId} />}
        {section === 'canchas' && <CanchasScreen profile={profile} leagueId={leagueId} />}
        {section === 'desempate-goleadores' && <DesempateGoleadoresScreen key={editionId} profile={profile} editionId={editionId} />}
        {section === 'desempate-equipos' && <DesempateEquiposScreen key={editionId} profile={profile} editionId={editionId} />}
        {section === 'publicaciones' && <PublicacionesScreen key={leagueId} profile={profile} leagueId={leagueId} editionId={editionId} />}
        {section === 'tiktok-videos' && (
          <TikTokVideosScreen key={`${leagueId}-${editionId}`} profile={profile} leagueId={leagueId} editionId={editionId} />
        )}
        {section === 'usuarios' && <UsuariosScreen key={leagueId} profile={profile} leagueId={leagueId} />}
        {section === 'planes-suscripcion' && <PlanesSuscripcionScreen profile={profile} />}
        {section === 'validar-suscripciones' && (
          <ValidarSuscripcionesScreen
            key={suscripcionAlerta || 'validar'}
            profile={profile}
            idSuscripcionInicial={suscripcionAlerta}
            onPendientesCambio={() => setAlertaVersion((actual) => actual + 1)}
          />
        )}
        {section === 'pago-suscripcion' && <PagoSuscripcionScreen />}
        {section === 'menu-roles' && <MenuRolesScreen profile={profile} leagueId={leagueId} />}
        {section === 'funcionalidades-roles' && <FuncionalidadesRolesScreen profile={profile} leagueId={leagueId} />}
        {section === 'cambio-clave' && <CambioClaveScreen />}
        {section === 'segundo-factor' && <SegundoFactorScreen />}
      </main>
      </div>
    </div>
    <AppFooter className="pie" />
    </div>
  )
}

export default App
