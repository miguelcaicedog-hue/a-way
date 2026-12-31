import { useEffect, useState, type FormEvent } from 'react'
import { api, encabezadoLiga } from './api'
import { puedeFuncionalidad } from './funcionalidades'

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

type PlanPublico = {
  id: string
  nombre: string
  periodoVigencia: string
  precio: number
}

type Mia = {
  id: string
  nombreLiga: string
  idPlanSuscripcion: string
  nombrePlan: string
  periodoVigencia: string
  precio: number
  validFrom: string
  validUntil: string
  ligaVencida: boolean
  pagoPendiente: boolean
  motivoRechazo: string
  estado: string
}

type HistorialPago = {
  id: string
  fechaCreacion: string
  nombrePlan: string
  periodoVigencia: string
  precio: number
  numeroComprobante: string
  montoDeclarado: number
  estadoPago: string
  motivoRechazo: string
}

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

function fechaTexto(valor: string) {
  if (!valor) return ''
  const fecha = new Date(`${valor}T00:00:00`)
  if (Number.isNaN(fecha.getTime())) return valor
  return fecha.toLocaleDateString('es-EC', { timeZone: 'America/Guayaquil' })
}

function fechaHoraTexto(valor: string) {
  if (!valor) return ''
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return valor
  return fecha.toLocaleString('es-EC', { timeZone: 'America/Guayaquil' })
}

function etiquetaEstadoPago(estado: string) {
  if (estado === 'VALIDADO') return 'Validado'
  if (estado === 'RECHAZADO') return 'Rechazado'
  return 'Pendiente'
}

function validarTransferencia(numeroComprobante: string, montoDeclarado: string) {
  if (!numeroComprobante.trim()) return 'El número de comprobante es obligatorio'
  const monto = Number(montoDeclarado.replace(',', '.'))
  if (!montoDeclarado.trim() || Number.isNaN(monto) || monto < 0) return 'El monto declarado es obligatorio'
  return null
}

function tipoReciboValido(archivo: File) {
  const tipo = archivo.type === 'image/jpg' ? 'image/jpeg' : archivo.type
  const nombre = archivo.name.toLowerCase()
  return TIPOS_RECIBO.includes(tipo) || nombre.endsWith('.pdf') || nombre.endsWith('.jpg') || nombre.endsWith('.jpeg') || nombre.endsWith('.png')
}

function validarRecibo(recibo: File | null) {
  if (!recibo) return 'Adjunta el recibo de la transferencia'
  if (!tipoReciboValido(recibo)) return 'El recibo debe ser PDF, JPG o PNG'
  if (recibo.size > 10 * 1024 * 1024) return 'El recibo debe pesar menos de 10 MB'
  return null
}

export function PagoSuscripcionScreen({ onSalir }: { onSalir?: () => void }) {
  const [mia, setMia] = useState<Mia | null>(null)
  const [planes, setPlanes] = useState<PlanPublico[]>([])
  const [historial, setHistorial] = useState<HistorialPago[]>([])
  const [idPlan, setIdPlan] = useState('')
  const [recibo, setRecibo] = useState<File | null>(null)
  const [numeroComprobante, setNumeroComprobante] = useState('')
  const [montoDeclarado, setMontoDeclarado] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  function cargar() {
    return Promise.all([
      api<Mia>('/api/suscripciones/mia'),
      api<PlanPublico[]>('/api/suscripciones/planes').catch(() => [] as PlanPublico[]),
      api<HistorialPago[]>('/api/suscripciones/mia/pagos').catch(() => [] as HistorialPago[]),
    ]).then(([actual, catalogo, pagos]) => {
      setMia(actual)
      setPlanes(catalogo)
      setHistorial(pagos)
      setIdPlan((actualPlan) => actualPlan || catalogo[0]?.id || actual.idPlanSuscripcion)
    })
  }

  useEffect(() => {
    cargar().catch((reason: Error) => setError(reason.message))
  }, [])

  async function enviarRecibo(ruta: string, method: string, extra?: Record<string, string>) {
    const problema = validarRecibo(recibo) || validarTransferencia(numeroComprobante, montoDeclarado)
    if (problema) {
      setError(problema)
      return
    }
    setEnviando(true)
    try {
      const body = new FormData()
      if (extra) {
        for (const [clave, valor] of Object.entries(extra)) {
          body.append(clave, valor)
        }
      }
      body.append('numeroComprobante', numeroComprobante.trim())
      body.append('montoDeclarado', montoDeclarado.trim().replace(',', '.'))
      body.append('recibo', recibo as File)
      const response = await fetch(`${apiBase}${ruta}`, {
        method,
        credentials: 'include',
        headers: encabezadoLiga(),
        body,
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        throw new Error(typeof payload.error === 'string' ? payload.error : 'No se pudo registrar el pago')
      }
      setRecibo(null)
      setNumeroComprobante('')
      setMontoDeclarado('')
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo registrar el pago')
    } finally {
      setEnviando(false)
    }
  }

  async function pagar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (!idPlan) {
      setError('Selecciona un plan')
      return
    }
    await enviarRecibo('/api/suscripciones/mia/pagos', 'POST', { idPlanSuscripcion: idPlan })
  }

  async function reemplazar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    await enviarRecibo('/api/suscripciones/mia/pagos/recibo', 'PUT')
  }

  const planElegido = planes.find((plan) => plan.id === idPlan)

  return (
    <section className="catalog">
      {mia && (
        <dl>
          <div><dt>Liga</dt><dd>{mia.nombreLiga}</dd></div>
          <div><dt>Plan actual</dt><dd>{mia.nombrePlan}</dd></div>
          <div><dt>Vigencia hasta</dt><dd>{fechaTexto(mia.validUntil)}</dd></div>
        </dl>
      )}
      {mia?.motivoRechazo && !mia.pagoPendiente && (
        <p className="down">El último recibo fue rechazado. Motivo: {mia.motivoRechazo}</p>
      )}
      {mia?.pagoPendiente && (
        <>
          <p>El pago quedó registrado. Espera a que se valide el recibo.</p>
          <form onSubmit={(event) => void reemplazar(event)}>
            <p>Si subiste el archivo equivocado, reemplaza el recibo mientras sigue pendiente.</p>
            <label>
              Número de comprobante
              <input value={numeroComprobante} maxLength={80} onChange={(event) => setNumeroComprobante(event.target.value)} />
            </label>
            <label>
              Monto declarado
              <input value={montoDeclarado} inputMode="decimal" onChange={(event) => setMontoDeclarado(event.target.value)} />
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
            {puedeFuncionalidad('pago-suscripcion:reemplazar') && (
              <button type="submit" disabled={enviando || !recibo || !numeroComprobante.trim() || !montoDeclarado.trim()}>Reemplazar recibo</button>
            )}
          </form>
        </>
      )}
      {mia && !mia.pagoPendiente && (
        <form onSubmit={(event) => void pagar(event)}>
          <p>Elige un plan y adjunta el recibo de la transferencia.</p>
          {planes.map((plan) => (
            <label key={plan.id} className="check">
              <input
                type="radio"
                name="plan"
                value={plan.id}
                checked={idPlan === plan.id}
                onChange={() => setIdPlan(plan.id)}
              />
              <span>
                {plan.nombre} · {etiquetaPeriodo(plan.periodoVigencia)} · {precioTexto(plan.precio)}
              </span>
            </label>
          ))}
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
            <input value={numeroComprobante} maxLength={80} onChange={(event) => setNumeroComprobante(event.target.value)} />
          </label>
          <label>
            Monto declarado
            <input value={montoDeclarado} inputMode="decimal" onChange={(event) => setMontoDeclarado(event.target.value)} />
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
          {puedeFuncionalidad('pago-suscripcion:pagar') && (
            <button type="submit" disabled={enviando || !recibo || !idPlan || !numeroComprobante.trim() || !montoDeclarado.trim()}>Pagar</button>
          )}
        </form>
      )}
      {mia && (
        <section>
          <h2>Historial de pagos</h2>
          <table>
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Plan</th>
                <th>Periodo</th>
                <th>Precio</th>
                <th>Comprobante</th>
                <th>Monto</th>
                <th>Estado</th>
                <th>Motivo</th>
              </tr>
            </thead>
            <tbody>
              {historial.map((pago) => (
                <tr key={pago.id}>
                  <td>{fechaHoraTexto(pago.fechaCreacion)}</td>
                  <td>{pago.nombrePlan}</td>
                  <td>{etiquetaPeriodo(pago.periodoVigencia)}</td>
                  <td>{precioTexto(pago.precio)}</td>
                  <td>{pago.numeroComprobante}</td>
                  <td>{precioTexto(pago.montoDeclarado)}</td>
                  <td>{etiquetaEstadoPago(pago.estadoPago)}</td>
                  <td>{pago.motivoRechazo}</td>
                </tr>
              ))}
              {historial.length === 0 && <tr><td colSpan={8}>No hay pagos.</td></tr>}
            </tbody>
          </table>
        </section>
      )}
      {!mia && error && <p className="down">{error}</p>}
      {onSalir && (
        <button type="button" className="ghost" onClick={onSalir}>Salir</button>
      )}
    </section>
  )
}
