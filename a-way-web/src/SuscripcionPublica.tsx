import { useEffect, useState, type FormEvent } from 'react'

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

type PlanPublico = {
  id: string
  nombre: string
  periodoVigencia: string
  precio: number
  orden?: number
}

type Politica = {
  longitudMinima: number
  requiereLetra: boolean
  requiereNumero: boolean
  requiereEspecial: boolean
}

type Paso = 'plan' | 'datos' | 'liga' | 'cuenta' | 'pago' | 'token' | 'exito'

const PERIODOS = [
  { id: 'MENSUAL', label: 'Mensual' },
  { id: 'TRIMESTRAL', label: 'Trimestral' },
  { id: 'SEMESTRAL', label: 'Semestral' },
  { id: 'ANUAL', label: 'Anual' },
]

const TIPOS_RECIBO = ['application/pdf', 'image/jpeg', 'image/png']

function etiquetaPeriodo(periodo: string) {
  return PERIODOS.find((item) => item.id === periodo)?.label ?? periodo
}

function precioTexto(valor: number) {
  return Number(valor ?? 0).toFixed(2)
}

function mensajeApi(status: number, body: Record<string, unknown>, respaldo: string) {
  const error = typeof body.error === 'string' ? body.error.trim() : ''
  const message = typeof body.message === 'string' ? body.message.trim() : ''
  const genericoSpring = /^(Bad Request|Unauthorized|Forbidden|Not Found|Internal Server Error|Bad Gateway|Service Unavailable)$/i
  if (error && !genericoSpring.test(error)) {
    return error
  }
  if (message && !genericoSpring.test(message)) {
    return message
  }
  if (status === 404) {
    return 'El servicio de suscripción no está disponible'
  }
  if (status === 409) {
    return 'El correo o la cédula ya están registrados'
  }
  if (status === 502 || status === 503 || status === 504) {
    return 'La API no está disponible'
  }
  if (status >= 500) {
    return 'Error interno de la API'
  }
  return respaldo
}

function esDuplicado(mensaje: string) {
  return /correo|cédula|cedula/i.test(mensaje) && /registrad|pertenecen/i.test(mensaje)
}

function faltantes(clave: string, politica: Politica | null) {
  if (!politica) {
    return ['No se pudo cargar la política de clave.']
  }
  const pendientes: string[] = []
  if (clave.length < politica.longitudMinima) {
    pendientes.push(`Debe tener al menos ${politica.longitudMinima} caracteres.`)
  }
  if (politica.requiereLetra && !/\p{L}/u.test(clave)) {
    pendientes.push('Debe incluir al menos una letra.')
  }
  if (politica.requiereNumero && !/\p{N}/u.test(clave)) {
    pendientes.push('Debe incluir al menos un número.')
  }
  if (politica.requiereEspecial && ![...clave].some((caracter) => !/\p{L}/u.test(caracter) && !/\p{N}/u.test(caracter))) {
    pendientes.push('Debe incluir al menos un caracter especial.')
  }
  return pendientes
}

function tipoReciboValido(file: File) {
  const tipo = (file.type || '').toLowerCase()
  if (TIPOS_RECIBO.includes(tipo) || tipo === 'image/jpg') {
    return true
  }
  return /\.(pdf|jpe?g|png)$/i.test(file.name)
}

async function leerJson(response: Response) {
  return (await response.json().catch(() => ({}))) as Record<string, unknown>
}

export function SuscripcionPublica({ onVolver }: { onVolver: () => void }) {
  const [paso, setPaso] = useState<Paso>('plan')
  const [planes, setPlanes] = useState<PlanPublico[]>([])
  const [idPlan, setIdPlan] = useState('')
  const [nombres, setNombres] = useState('')
  const [cedula, setCedula] = useState('')
  const [correo, setCorreo] = useState('')
  const [telefono, setTelefono] = useState('')
  const [nombreLiga, setNombreLiga] = useState('')
  const [nombreUsuario, setNombreUsuario] = useState('')
  const [password, setPassword] = useState('')
  const [verPassword, setVerPassword] = useState(false)
  const [recibo, setRecibo] = useState<File | null>(null)
  const [numeroComprobante, setNumeroComprobante] = useState('')
  const [montoDeclarado, setMontoDeclarado] = useState('')
  const [idSuscripcionPendiente, setIdSuscripcionPendiente] = useState('')
  const [token, setToken] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const [cargandoPlanes, setCargandoPlanes] = useState(true)
  const [politica, setPolitica] = useState<Politica | null>(null)
  const pendientesClave = faltantes(password, politica)

  useEffect(() => {
    let cancelled = false
    fetch(`${apiBase}/api/auth/politica-clave`, { credentials: 'include' })
      .then(async (response) => {
        const body = await leerJson(response)
        if (!response.ok) {
          throw new Error(mensajeApi(response.status, body, 'No se pudo cargar la política de clave'))
        }
        if (!cancelled) {
          setPolitica({
            longitudMinima: Number(body.longitudMinima ?? 0),
            requiereLetra: body.requiereLetra === true,
            requiereNumero: body.requiereNumero === true,
            requiereEspecial: body.requiereEspecial === true,
          })
        }
      })
      .catch((reason: unknown) => {
        if (!cancelled) {
          setError(reason instanceof Error ? reason.message : 'No se pudo cargar la política de clave')
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    let cancelled = false
    setCargandoPlanes(true)
    fetch(`${apiBase}/api/suscripciones/planes`, { credentials: 'include' })
      .then(async (response) => {
        const body = await response.json().catch(() => ([]))
        if (!response.ok) {
          const payload = (body && typeof body === 'object' && !Array.isArray(body) ? body : {}) as Record<string, unknown>
          throw new Error(mensajeApi(response.status, payload, 'No se pudieron cargar los planes'))
        }
        const lista = Array.isArray(body) ? body as PlanPublico[] : []
        const ordenados = [...lista].sort((a, b) => (a.orden ?? 0) - (b.orden ?? 0) || a.nombre.localeCompare(b.nombre))
        if (!cancelled) {
          setPlanes(ordenados)
          setIdPlan((actual) => actual || ordenados[0]?.id || '')
        }
      })
      .catch((reason: unknown) => {
        if (!cancelled) {
          setError(reason instanceof Error ? reason.message : 'No se pudieron cargar los planes')
        }
      })
      .finally(() => {
        if (!cancelled) {
          setCargandoPlanes(false)
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  function continuarPlan(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (!idPlan) {
      setError('Elige un plan')
      return
    }
    setPaso('datos')
  }

  function continuarDatos(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (!nombres.trim() || !cedula.trim() || !correo.trim() || !telefono.trim()) {
      setError('Nombres, cédula, correo y teléfono son obligatorios')
      return
    }
    setPaso('liga')
  }

  function continuarLiga(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (!nombreLiga.trim()) {
      setError('El nombre de la liga es obligatorio')
      return
    }
    setPaso('cuenta')
  }

  function continuarCuenta(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (!nombreUsuario.trim() || !password) {
      setError('Usuario y contraseña son obligatorios')
      return
    }
    if (pendientesClave.length > 0) {
      setError(pendientesClave.join(' '))
      return
    }
    setPaso('pago')
  }

  async function suscribir(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setAviso(null)
    if (pendientesClave.length > 0) {
      setError(pendientesClave.join(' '))
      setPaso('cuenta')
      return
    }
    if (!numeroComprobante.trim()) {
      setError('El número de comprobante es obligatorio')
      return
    }
    const monto = Number(montoDeclarado.replace(',', '.'))
    if (!montoDeclarado.trim() || Number.isNaN(monto) || monto < 0) {
      setError('El monto declarado es obligatorio')
      return
    }
    if (!recibo) {
      setError('Adjunta el recibo de la transferencia')
      return
    }
    if (!tipoReciboValido(recibo)) {
      setError('El recibo debe ser PDF, JPG o PNG')
      return
    }
    if (recibo.size > 10 * 1024 * 1024) {
      setError('El recibo debe pesar menos de 10 MB')
      return
    }
    setEnviando(true)
    try {
      const body = new FormData()
      body.append('idPlanSuscripcion', idPlan)
      body.append('nombres', nombres.trim())
      body.append('cedula', cedula.trim())
      body.append('correo', correo.trim())
      body.append('telefono', telefono.trim())
      body.append('nombreLiga', nombreLiga.trim().toLocaleUpperCase('es'))
      body.append('nombreUsuario', nombreUsuario.trim().toLocaleLowerCase('es'))
      body.append('password', password)
      body.append('metodoPago', 'TRANSFERENCIA')
      body.append('numeroComprobante', numeroComprobante.trim())
      body.append('montoDeclarado', montoDeclarado.trim().replace(',', '.'))
      body.append('recibo', recibo)
      const response = await fetch(`${apiBase}/api/suscripciones/iniciar`, {
        method: 'POST',
        credentials: 'include',
        body,
      })
      const payload = await leerJson(response)
      if (!response.ok) {
        const mensaje = mensajeApi(response.status, payload, 'No se pudo iniciar la suscripción')
        setError(mensaje)
        if (esDuplicado(mensaje)) {
          setPaso('datos')
        } else if (/usuario ya existe/i.test(mensaje)) {
          setPaso('cuenta')
        }
        return
      }
      const id = typeof payload.idSuscripcionPendiente === 'string' ? payload.idSuscripcionPendiente : ''
      if (!id) {
        setError('La API no devolvió el identificador de la suscripción')
        return
      }
      setIdSuscripcionPendiente(id)
      setToken('')
      setAviso('Enviamos un código al correo. Ingrésalo para confirmar la suscripción.')
      setPaso('token')
    } catch {
      setError('No se pudo contactar la API')
    } finally {
      setEnviando(false)
    }
  }

  async function confirmar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setAviso(null)
    if (!/^\d{4}$/.test(token.trim())) {
      setError('Ingresa el código de 4 dígitos enviado al correo')
      return
    }
    setEnviando(true)
    try {
      const response = await fetch(`${apiBase}/api/suscripciones/confirmar`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ idSuscripcionPendiente, token: token.trim() }),
      })
      const payload = await leerJson(response)
      if (!response.ok) {
        setError(mensajeApi(response.status, payload, 'No se pudo confirmar la suscripción'))
        return
      }
      setPaso('exito')
    } catch {
      setError('No se pudo contactar la API')
    } finally {
      setEnviando(false)
    }
  }

  async function reenviar() {
    setError(null)
    setAviso(null)
    setEnviando(true)
    try {
      const response = await fetch(`${apiBase}/api/suscripciones/reenviar`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ idSuscripcionPendiente }),
      })
      const payload = await leerJson(response)
      if (!response.ok) {
        setError(mensajeApi(response.status, payload, 'No se pudo reenviar el código'))
        return
      }
      const mensaje = typeof payload.mensaje === 'string'
        ? payload.mensaje
        : 'Enviamos un nuevo código al correo.'
      setAviso(mensaje)
    } catch {
      setError('No se pudo contactar la API')
    } finally {
      setEnviando(false)
    }
  }

  const planElegido = planes.find((plan) => plan.id === idPlan)

  return (
    <>
      <p>Suscripción de una liga</p>
      {paso === 'plan' && (
        <form onSubmit={continuarPlan}>
          <p>Elige un plan.</p>
          {cargandoPlanes && <p>Cargando planes…</p>}
          {!cargandoPlanes && planes.length === 0 && <p>No hay planes activos.</p>}
          <div className="nuevo-pago-planes">
            {planes.map((plan) => (
              <label key={plan.id} className={idPlan === plan.id ? 'nuevo-pago-plan elegido' : 'nuevo-pago-plan'}>
                <input
                  type="radio"
                  name="plan"
                  value={plan.id}
                  checked={idPlan === plan.id}
                  onChange={() => setIdPlan(plan.id)}
                />
                <span className="nuevo-pago-plan-nombre">{plan.nombre}</span>
                <span className="nuevo-pago-plan-periodo">{etiquetaPeriodo(plan.periodoVigencia)}</span>
                <strong>{precioTexto(plan.precio)}</strong>
              </label>
            ))}
          </div>
          {error && <p className="down">{error}</p>}
          <button type="submit" disabled={cargandoPlanes || !idPlan}>
            Continuar
          </button>
          <button type="button" className="ghost" onClick={onVolver}>
            Volver al ingreso
          </button>
        </form>
      )}
      {paso === 'datos' && (
        <form onSubmit={continuarDatos}>
          <label>
            Nombres
            <input value={nombres} maxLength={160} required onChange={(event) => setNombres(event.target.value)} />
          </label>
          <label>
            Cédula
            <input value={cedula} maxLength={20} required onChange={(event) => setCedula(event.target.value)} />
          </label>
          <label>
            Correo
            <input type="email" value={correo} maxLength={255} required onChange={(event) => setCorreo(event.target.value)} />
          </label>
          <label>
            Número de teléfono
            <input value={telefono} maxLength={30} required onChange={(event) => setTelefono(event.target.value)} />
          </label>
          {error && <p className="down">{error}</p>}
          <button type="submit">Continuar</button>
          <button type="button" className="ghost" onClick={() => { setError(null); setPaso('plan') }}>
            Atrás
          </button>
          <button type="button" className="ghost" onClick={onVolver}>
            Volver al ingreso
          </button>
        </form>
      )}
      {paso === 'liga' && (
        <form onSubmit={continuarLiga}>
          <label>
            Nombre de la liga
            <input
              value={nombreLiga}
              maxLength={160}
              required
              autoCapitalize="characters"
              onChange={(event) => setNombreLiga(event.target.value.toLocaleUpperCase('es'))}
            />
          </label>
          {error && <p className="down">{error}</p>}
          <button type="submit">Continuar</button>
          <button type="button" className="ghost" onClick={() => { setError(null); setPaso('datos') }}>
            Atrás
          </button>
          <button type="button" className="ghost" onClick={onVolver}>
            Volver al ingreso
          </button>
        </form>
      )}
      {paso === 'cuenta' && (
        <form onSubmit={continuarCuenta}>
          <label>
            Nombre de usuario
            <input
              value={nombreUsuario}
              maxLength={80}
              autoComplete="username"
              autoCapitalize="none"
              required
              onChange={(event) => setNombreUsuario(event.target.value.toLocaleLowerCase('es'))}
            />
          </label>
          <label>
            Contraseña
            <span className="clave-linea">
              <input
                type={verPassword ? 'text' : 'password'}
                value={password}
                autoComplete="new-password"
                required
                onChange={(event) => setPassword(event.target.value)}
              />
              <button type="button" className="ghost" onClick={() => setVerPassword((valor) => !valor)}>
                {verPassword ? 'Ocultar' : 'Ver'}
              </button>
            </span>
          </label>
          {password.length > 0 && pendientesClave.length > 0 && (
            <ul className="clave-requisitos">
              {pendientesClave.map((item) => <li key={item}>{item}</li>)}
            </ul>
          )}
          {error && <p className="down">{error}</p>}
          <button type="submit" disabled={!politica || pendientesClave.length > 0}>Continuar</button>
          <button type="button" className="ghost" onClick={() => { setError(null); setPaso('liga') }}>
            Atrás
          </button>
          <button type="button" className="ghost" onClick={onVolver}>
            Volver al ingreso
          </button>
        </form>
      )}
      {paso === 'pago' && (
        <form onSubmit={suscribir}>
          {planElegido && (
            <p>
              Plan: {planElegido.nombre} · {etiquetaPeriodo(planElegido.periodoVigencia)} · {precioTexto(planElegido.precio)}
            </p>
          )}
          <label>
            Método de pago
            <input value="TRANSFERENCIA" readOnly />
          </label>
          <label>
            Número de comprobante
            <input value={numeroComprobante} maxLength={80} required onChange={(event) => setNumeroComprobante(event.target.value)} />
          </label>
          <label>
            Monto declarado
            <input value={montoDeclarado} inputMode="decimal" required onChange={(event) => setMontoDeclarado(event.target.value)} />
          </label>
          <label>
            Recibo
            <input
              type="file"
              accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
              onChange={(event) => setRecibo(event.target.files?.[0] ?? null)}
            />
          </label>
          {recibo && <p>{recibo.name}</p>}
          {error && <p className="down">{error}</p>}
          <button type="submit" disabled={enviando || !recibo || !numeroComprobante.trim() || !montoDeclarado.trim()}>
            Suscribir
          </button>
          <button type="button" className="ghost" disabled={enviando} onClick={() => { setError(null); setPaso('cuenta') }}>
            Atrás
          </button>
          <button type="button" className="ghost" disabled={enviando} onClick={onVolver}>
            Volver al ingreso
          </button>
        </form>
      )}
      {paso === 'token' && (
        <form onSubmit={confirmar}>
          <p>Revisa el correo e ingresa el código de 4 dígitos.</p>
          <label>
            Código
            <input
              value={token}
              inputMode="numeric"
              autoComplete="one-time-code"
              maxLength={4}
              required
              onChange={(event) => setToken(event.target.value.replace(/\D/g, '').slice(0, 4))}
            />
          </label>
          {aviso && <p className="ok">{aviso}</p>}
          {error && <p className="down">{error}</p>}
          <button type="submit" disabled={enviando || !/^\d{4}$/.test(token.trim())}>
            Confirmar
          </button>
          <button type="button" className="ghost" disabled={enviando || !idSuscripcionPendiente} onClick={() => { void reenviar() }}>
            Reenviar código
          </button>
          <button type="button" className="ghost" disabled={enviando} onClick={onVolver}>
            Volver al ingreso
          </button>
        </form>
      )}
      {paso === 'exito' && (
        <form onSubmit={(event) => { event.preventDefault(); onVolver() }}>
          <p className="ok">La suscripción quedó confirmada. Ya puedes iniciar sesión.</p>
          <p>La liga queda activa durante 2 semanas.</p>
          <button type="submit">Ir al ingreso</button>
        </form>
      )}
    </>
  )
}
