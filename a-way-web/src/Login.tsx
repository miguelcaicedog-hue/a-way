import { useEffect, useRef, useState, type FormEvent } from 'react'
import logoSistema from './assets/logo-sistema.png'
import { AppFooter } from './AppFooter'
import { SegundoFactorLogin } from './SegundoFactorLogin'
import { SuscripcionPublica } from './SuscripcionPublica'

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

export type ProfileIngreso = {
  username: string
  displayName: string
  master: boolean
  hasFoto?: boolean
  sessionTimeoutMinutes?: number
  memberships: { leagueId: string; leagueName: string; role: string }[]
  opciones?: string[]
  funcionalidades?: string[]
  claveTemporal?: boolean
  tieneLigaVigente?: boolean
}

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
  if (status === 429) {
    return 'Demasiados intentos. Espera 15 minutos.'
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

export function LoginScreen({ onIngreso }: { onIngreso: (profile: ProfileIngreso) => void }) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [paso, setPaso] = useState<'usuario' | 'clave' | 'token' | 'perfil'>('usuario')
  const [token, setToken] = useState('')
  const [nombre, setNombre] = useState('')
  const [alias, setAlias] = useState('')
  const [claveNueva, setClaveNueva] = useState('')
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
  const claveRef = useRef<HTMLInputElement>(null)

  useEffect(() => {
    if (paso === 'clave' && !pendienteSegundoFactor && !olvide && !suscripcion) {
      claveRef.current?.focus()
    }
  }, [paso, pendienteSegundoFactor, olvide, suscripcion])

  function aplicarPerfilIngreso(siguiente: ProfileIngreso) {
    setPassword('')
    setOlvide(false)
    setSuscripcion(false)
    setOlvideMensaje(null)
    setClaveTemporalLista(false)
    setClaveTemporalIngreso('')
    setPendienteSegundoFactor(false)
    setCodigoSegundoFactor('')
    setRespaldoSegundoFactor(false)
    onIngreso(siguiente)
  }

  async function onSiguiente(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/identificar`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ identificador: username.trim() }),
      })
      const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
      if (!response.ok) {
        setLoginError(mensajeLogin(response.status, body))
        return
      }
      setPassword('')
      setToken('')
      setPaso(body.siguiente === 'TOKEN' ? 'token' : 'clave')
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  async function onToken(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/invitacion`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ correo: username.trim(), token: token.trim() }),
      })
      const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
      if (!response.ok) {
        setLoginError(mensajeLogin(response.status, body))
        return
      }
      setPaso('perfil')
      setNombre('')
      setAlias('')
      setClaveNueva('')
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  async function onCompletar(event: FormEvent) {
    event.preventDefault()
    setSubmitting(true)
    setLoginError(null)
    try {
      const response = await fetch(`${apiBase}/api/auth/invitacion/completar`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ nombre: nombre.trim(), alias: alias.trim(), clave: claveNueva }),
      })
      const body = (await response.json().catch(() => ({}))) as Record<string, unknown>
      if (!response.ok) {
        setLoginError(mensajeLogin(response.status, body))
        return
      }
      aplicarPerfilIngreso(body as unknown as ProfileIngreso)
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
  }

  function volverAlUsuario() {
    setPaso('usuario')
    setPassword('')
    setToken('')
    setNombre('')
    setAlias('')
    setClaveNueva('')
    setLoginError(null)
  }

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
      const body = await response.json() as ProfileIngreso | { requiereSegundoFactor?: boolean }
      if (pideSegundoFactor(body)) {
        setPendienteSegundoFactor(true)
        setCodigoSegundoFactor('')
        setRespaldoSegundoFactor(false)
        setPassword('')
        return
      }
      aplicarPerfilIngreso(body as ProfileIngreso)
    } catch {
      setLoginError('No se pudo contactar la API')
    } finally {
      setSubmitting(false)
    }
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
      aplicarPerfilIngreso(body as unknown as ProfileIngreso)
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
      const body = await response.json() as ProfileIngreso | { requiereSegundoFactor?: boolean }
      if (pideSegundoFactor(body)) {
        setPendienteSegundoFactor(true)
        setCodigoSegundoFactor('')
        setRespaldoSegundoFactor(false)
        setClaveTemporalIngreso('')
        return
      }
      aplicarPerfilIngreso(body as ProfileIngreso)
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

  return (
    <div className={suscripcion ? 'login-screen suscripcion' : 'login-screen'}>
      <div className="login-cuerpo">
      <main>
        <div className="login-logo">
          <img src={logoSistema} alt="A-WAY" />
        </div>
        {!suscripcion && <p>Ingreso a la administración</p>}
        {pendienteSegundoFactor ? (
          <SegundoFactorLogin
            respaldo={respaldoSegundoFactor}
            codigo={codigoSegundoFactor}
            error={loginError}
            enviando={submitting}
            onCodigo={setCodigoSegundoFactor}
            onSubmit={(event) => { void onSegundoFactor(event) }}
            onAlternarRespaldo={() => {
              setRespaldoSegundoFactor((valor) => !valor)
              setCodigoSegundoFactor('')
              setLoginError(null)
            }}
            onVolver={() => { void volverDesdeSegundoFactor() }}
          />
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
        ) : paso === 'usuario' ? (
          <form onSubmit={onSiguiente}>
            <label>
              Usuario o correo
              <input
                name="username"
                autoComplete="username"
                value={username}
                onChange={(event) => setUsername(event.target.value)}
              />
            </label>
            {loginError && <p className="down">{loginError}</p>}
            <button type="submit" disabled={submitting || username.trim() === ''}>
              Siguiente
            </button>
            <button type="button" className="ghost" onClick={() => { setOlvide(true); setLoginError(null) }}>
              Olvidé mi clave
            </button>
            <button type="button" className="ghost" onClick={() => { setSuscripcion(true); setLoginError(null) }}>
              Suscripción
            </button>
          </form>
        ) : paso === 'clave' ? (
          <form onSubmit={onLogin}>
            <label>
              Usuario o correo
              <input name="username" autoComplete="username" value={username} readOnly />
            </label>
            <label>
              Clave
              <input
                ref={claveRef}
                name="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
              />
            </label>
            {loginError && <p className="down">{loginError}</p>}
            <button type="submit" disabled={submitting || password === ''}>
              Entrar
            </button>
            <button type="button" className="ghost" onClick={volverAlUsuario}>
              Volver
            </button>
          </form>
        ) : paso === 'token' ? (
          <form onSubmit={onToken}>
            <label>
              Usuario o correo
              <input name="username" autoComplete="username" value={username} readOnly />
            </label>
            <label>
              Token de invitación
              <input
                name="token"
                inputMode="numeric"
                autoComplete="one-time-code"
                maxLength={4}
                value={token}
                onChange={(event) => setToken(event.target.value.replace(/\D/g, '').slice(0, 4))}
              />
            </label>
            {loginError && <p className="down">{loginError}</p>}
            <button type="submit" disabled={submitting || token.trim().length !== 4}>
              Continuar
            </button>
            <button type="button" className="ghost" onClick={volverAlUsuario}>
              Volver
            </button>
          </form>
        ) : (
          <form onSubmit={onCompletar}>
            <label>
              Nombre
              <input
                name="nombre"
                autoComplete="name"
                value={nombre}
                onChange={(event) => setNombre(event.target.value)}
              />
            </label>
            <label>
              Alias de usuario
              <input
                name="alias"
                autoComplete="username"
                value={alias}
                onChange={(event) => setAlias(event.target.value)}
              />
            </label>
            <label>
              Clave
              <input
                name="clave"
                type="password"
                autoComplete="new-password"
                value={claveNueva}
                onChange={(event) => setClaveNueva(event.target.value)}
              />
            </label>
            {loginError && <p className="down">{loginError}</p>}
            <button type="submit" disabled={submitting || nombre.trim() === '' || alias.trim() === '' || claveNueva === ''}>
              Guardar
            </button>
          </form>
        )}
      </main>
      </div>
      <AppFooter className="login-pie" />
    </div>
  )
}
