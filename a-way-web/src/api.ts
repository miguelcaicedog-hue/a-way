const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

let ligaSeleccionada = ''

export function fijarLigaSeleccionada(leagueId: string) {
  ligaSeleccionada = leagueId
}

export function encabezadoLiga(): Record<string, string> {
  return ligaSeleccionada ? { 'X-Liga-Id': ligaSeleccionada } : {}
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
    if (response.status === 401 && !path.startsWith('/api/auth/login')) {
      window.dispatchEvent(new Event('away-sesion-expirada'))
    }
    const message = typeof body.error === 'string' ? body.error : `HTTP ${response.status}`
    throw new Error(message)
  }
  window.dispatchEvent(new Event('away-actividad'))
  return body as T
}
