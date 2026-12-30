import { useEffect, useState, type FormEvent } from 'react'
import QRCode from 'qrcode'
import { api } from './api'
import { puedeFuncionalidad } from './funcionalidades'

type Estado = {
  activo: boolean
  pendiente: boolean
}

type Inicio = {
  secreto: string
  uri: string
}

type Codigos = {
  codigos: string[]
}

function CampoCodigo({
  etiqueta, valor, respaldo, onChange,
}: {
  etiqueta: string
  valor: string
  respaldo: boolean
  onChange: (valor: string) => void
}) {
  return (
    <label>
      {etiqueta}
      <input
        name="codigo"
        inputMode={respaldo ? 'text' : 'numeric'}
        autoComplete={respaldo ? 'off' : 'one-time-code'}
        value={valor}
        onChange={(event) => onChange(event.target.value)}
      />
    </label>
  )
}

export function SegundoFactorScreen() {
  const [estado, setEstado] = useState<Estado | null>(null)
  const [inicio, setInicio] = useState<Inicio | null>(null)
  const [qr, setQr] = useState<string | null>(null)
  const [codigo, setCodigo] = useState('')
  const [claveDesactivar, setClaveDesactivar] = useState('')
  const [codigoDesactivar, setCodigoDesactivar] = useState('')
  const [respaldoDesactivar, setRespaldoDesactivar] = useState(false)
  const [claveRegenerar, setClaveRegenerar] = useState('')
  const [codigoRegenerar, setCodigoRegenerar] = useState('')
  const [respaldoRegenerar, setRespaldoRegenerar] = useState(false)
  const [codigos, setCodigos] = useState<string[] | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState(false)

  async function cargarEstado() {
    const siguiente = await api<Estado>('/api/auth/segundo-factor')
    setEstado(siguiente)
    return siguiente
  }

  useEffect(() => {
    cargarEstado().catch((reason: Error) => setError(reason.message))
  }, [])

  useEffect(() => {
    if (!inicio) {
      setQr(null)
      return
    }
    let cancelled = false
    QRCode.toDataURL(inicio.uri, { width: 220, margin: 1 })
      .then((dataUrl) => {
        if (!cancelled) {
          setQr(dataUrl)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setQr(null)
          setError('No se pudo generar el código QR')
        }
      })
    return () => {
      cancelled = true
    }
  }, [inicio])

  async function activar() {
    setOcupado(true)
    setError(null)
    setAviso(null)
    setCodigos(null)
    try {
      const siguiente = await api<Inicio>('/api/auth/segundo-factor/iniciar', { method: 'POST' })
      setInicio(siguiente)
      setCodigo('')
      setEstado((actual) => (actual ? { ...actual, pendiente: true } : { activo: false, pendiente: true }))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo iniciar el segundo factor')
    } finally {
      setOcupado(false)
    }
  }

  async function confirmar(event: FormEvent) {
    event.preventDefault()
    setOcupado(true)
    setError(null)
    setAviso(null)
    try {
      const respuesta = await api<Codigos>('/api/auth/segundo-factor/confirmar', {
        method: 'POST',
        body: JSON.stringify({ codigo }),
      })
      setInicio(null)
      setCodigo('')
      setCodigos(respuesta.codigos)
      setAviso('Segundo factor activado. Guarda estos códigos de respaldo; solo se muestran una vez.')
      await cargarEstado()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo confirmar el segundo factor')
    } finally {
      setOcupado(false)
    }
  }

  async function desactivar(event: FormEvent) {
    event.preventDefault()
    setOcupado(true)
    setError(null)
    setAviso(null)
    try {
      await api<void>('/api/auth/segundo-factor/desactivar', {
        method: 'POST',
        body: JSON.stringify({ clave: claveDesactivar, codigo: codigoDesactivar }),
      })
      setClaveDesactivar('')
      setCodigoDesactivar('')
      setRespaldoDesactivar(false)
      setCodigos(null)
      setAviso('Segundo factor desactivado')
      await cargarEstado()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo desactivar el segundo factor')
    } finally {
      setOcupado(false)
    }
  }

  async function regenerar(event: FormEvent) {
    event.preventDefault()
    setOcupado(true)
    setError(null)
    setAviso(null)
    try {
      const respuesta = await api<Codigos>('/api/auth/segundo-factor/codigos-respaldo', {
        method: 'POST',
        body: JSON.stringify({ clave: claveRegenerar, codigo: codigoRegenerar }),
      })
      setClaveRegenerar('')
      setCodigoRegenerar('')
      setRespaldoRegenerar(false)
      setCodigos(respuesta.codigos)
      setAviso('Códigos de respaldo regenerados. Los anteriores ya no sirven.')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudieron regenerar los códigos')
    } finally {
      setOcupado(false)
    }
  }

  return (
    <section className="catalog">
      {aviso && <p className="ok">{aviso}</p>}
      {error && <p className="down">{error}</p>}
      {estado && (
        <p>
          {estado.activo
            ? 'El segundo factor está activo. Al ingresar se pedirá el código de Google Authenticator o un código de respaldo.'
            : estado.pendiente
              ? 'Hay un alta pendiente. Escanea el código QR o carga el secreto y confirma con el código actual.'
              : 'El segundo factor está inactivo. Puedes activarlo con Google Authenticator.'}
        </p>
      )}
      {codigos && (
        <div>
          <p>Guarda estos códigos de respaldo en un lugar seguro:</p>
          <ul>
            {codigos.map((item) => <li key={item}><code>{item}</code></li>)}
          </ul>
        </div>
      )}
      {estado && !estado.activo && !inicio && puedeFuncionalidad('segundo-factor:activar') && (
        <button type="button" disabled={ocupado} onClick={() => { void activar() }}>
          Activar
        </button>
      )}
      {inicio && (
        <form onSubmit={confirmar}>
          <h2>Activar segundo factor</h2>
          <p>Escanea este código QR con Google Authenticator o carga el secreto a mano.</p>
          {qr && <img src={qr} alt="Código QR para Google Authenticator" width={220} height={220} />}
          <p>
            Secreto para carga manual: <code>{inicio.secreto}</code>
          </p>
          <CampoCodigo etiqueta="Código de 6 dígitos" valor={codigo} respaldo={false} onChange={setCodigo} />
          {puedeFuncionalidad('segundo-factor:confirmar') && (
            <button type="submit" disabled={ocupado || codigo.trim() === ''}>Confirmar</button>
          )}
        </form>
      )}
      {estado?.activo && (
        <>
          {puedeFuncionalidad('segundo-factor:desactivar') && (
            <form onSubmit={desactivar}>
              <h2>Desactivar</h2>
              <label>
                Clave actual
                <input
                  name="clave"
                  type="password"
                  autoComplete="current-password"
                  value={claveDesactivar}
                  onChange={(event) => setClaveDesactivar(event.target.value)}
                />
              </label>
              <CampoCodigo
                etiqueta={respaldoDesactivar ? 'Código de respaldo' : 'Código de Google Authenticator'}
                valor={codigoDesactivar}
                respaldo={respaldoDesactivar}
                onChange={setCodigoDesactivar}
              />
              <button type="button" className="ghost" onClick={() => { setRespaldoDesactivar((valor) => !valor); setCodigoDesactivar('') }}>
                {respaldoDesactivar ? 'Usar código de Google Authenticator' : 'Usar un código de respaldo'}
              </button>
              <button type="submit" disabled={ocupado || claveDesactivar === '' || codigoDesactivar.trim() === ''}>Desactivar</button>
            </form>
          )}
          {puedeFuncionalidad('segundo-factor:regenerar-codigos') && (
            <form onSubmit={regenerar}>
              <h2>Regenerar códigos</h2>
              <p>Los códigos de respaldo anteriores dejarán de servir.</p>
              <label>
                Clave actual
                <input
                  name="claveRegenerar"
                  type="password"
                  autoComplete="current-password"
                  value={claveRegenerar}
                  onChange={(event) => setClaveRegenerar(event.target.value)}
                />
              </label>
              <CampoCodigo
                etiqueta={respaldoRegenerar ? 'Código de respaldo' : 'Código de Google Authenticator'}
                valor={codigoRegenerar}
                respaldo={respaldoRegenerar}
                onChange={setCodigoRegenerar}
              />
              <button type="button" className="ghost" onClick={() => { setRespaldoRegenerar((valor) => !valor); setCodigoRegenerar('') }}>
                {respaldoRegenerar ? 'Usar código de Google Authenticator' : 'Usar un código de respaldo'}
              </button>
              <button type="submit" disabled={ocupado || claveRegenerar === '' || codigoRegenerar.trim() === ''}>Regenerar códigos</button>
            </form>
          )}
        </>
      )}
    </section>
  )
}
