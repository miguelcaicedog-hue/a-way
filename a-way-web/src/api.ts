import { pedirCodigoSegundoFactor } from './segundoFactorAccion'

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

let ligaSeleccionada = ''

export function fijarLigaSeleccionada(leagueId: string) {
  ligaSeleccionada = leagueId
}

export function encabezadoLiga(): Record<string, string> {
  return ligaSeleccionada ? { 'X-Liga-Id': ligaSeleccionada } : {}
}

function sesionDeIngreso(path: string, method?: string) {
  if (path.startsWith('/api/auth/login')) {
    return true
  }
  const verbo = (method ?? 'GET').toUpperCase()
  return verbo === 'POST' && (path === '/api/auth/segundo-factor' || path === '/api/auth/cancelar-segundo-factor'
    || path === '/api/auth/identificar' || path === '/api/auth/invitacion' || path === '/api/auth/invitacion/completar')
}

export async function fetchAutorizado(path: string, options: RequestInit = {}, reintento = false): Promise<Response> {
  const headers = new Headers(options.headers ?? {})
  if (!headers.has('X-Liga-Id') && ligaSeleccionada) {
    headers.set('X-Liga-Id', ligaSeleccionada)
  }
  const destino = path.startsWith('http') || (apiBase && path.startsWith(apiBase)) ? path : `${apiBase}${path}`
  const response = await fetch(destino, {
    ...options,
    credentials: 'include',
    headers,
  })
  if (response.status !== 428 || reintento) {
    return response
  }
  const body = await response.clone().json().catch(() => ({})) as { error?: string; funcionalidad?: string }
  if (body.error !== 'SEGUNDO_FACTOR_REQUERIDO' || !body.funcionalidad) {
    return response
  }
  const codigo = await pedirCodigoSegundoFactor()
  if (!codigo) {
    throw new Error('Se canceló el segundo factor')
  }
  const autorizacion = await fetch(`${apiBase}/api/auth/segundo-factor/autorizar`, {
    method: 'POST',
    credentials: 'include',
    headers: { 'Content-Type': 'application/json', ...encabezadoLiga() },
    body: JSON.stringify({ codigo, funcionalidad: body.funcionalidad }),
  })
  if (!autorizacion.ok) {
    const fallo = await autorizacion.json().catch(() => ({})) as { error?: string }
    throw new Error(typeof fallo.error === 'string' ? fallo.error : 'El código de segundo factor no es válido')
  }
  return fetchAutorizado(path, options, true)
}

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const headers = new Headers(options.headers ?? {})
  if (!headers.has('Content-Type') && options.body && !(options.body instanceof FormData)) {
    headers.set('Content-Type', 'application/json')
  }
  const response = await fetchAutorizado(path, { ...options, headers })
  if (response.status === 204) {
    window.dispatchEvent(new Event('away-actividad'))
    return undefined as T
  }
  const body = await response.json().catch(() => ({}))
  if (!response.ok) {
    if (response.status === 401 && !sesionDeIngreso(path, options.method)) {
      window.dispatchEvent(new Event('away-sesion-expirada'))
    }
    const message = typeof body.error === 'string' ? body.error : `HTTP ${response.status}`
    throw new Error(message)
  }
  window.dispatchEvent(new Event('away-actividad'))
  return body as T
}
