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

export async function api<T>(path: string, options: RequestInit = {}): Promise<T> {
  const response = await fetch(`${apiBase}${path}`, {
    ...options,
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      ...encabezadoLiga(),
      ...(options.headers ?? {}),
    },
  })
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
