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
  estado: string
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

function tipoReciboValido(archivo: File) {
  const tipo = archivo.type === 'image/jpg' ? 'image/jpeg' : archivo.type
  const nombre = archivo.name.toLowerCase()
  return TIPOS_RECIBO.includes(tipo) || nombre.endsWith('.pdf') || nombre.endsWith('.jpg') || nombre.endsWith('.jpeg') || nombre.endsWith('.png')
}

export function PagoSuscripcionScreen({ onSalir }: { onSalir?: () => void }) {
  const [mia, setMia] = useState<Mia | null>(null)
  const [planes, setPlanes] = useState<PlanPublico[]>([])
  const [idPlan, setIdPlan] = useState('')
  const [recibo, setRecibo] = useState<File | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  function cargar() {
    return Promise.all([
      api<Mia>('/api/suscripciones/mia'),
      api<PlanPublico[]>('/api/suscripciones/planes').catch(() => [] as PlanPublico[]),
    ]).then(([actual, catalogo]) => {
      setMia(actual)
      setPlanes(catalogo)
      setIdPlan((actualPlan) => actualPlan || catalogo[0]?.id || actual.idPlanSuscripcion)
    })
  }

  useEffect(() => {
    cargar().catch((reason: Error) => setError(reason.message))
  }, [])

  async function pagar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    if (!idPlan) {
      setError('Selecciona un plan')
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
      body.append('recibo', recibo)
      const response = await fetch(`${apiBase}/api/suscripciones/mia/pagos`, {
        method: 'POST',
        credentials: 'include',
        headers: encabezadoLiga(),
        body,
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        throw new Error(typeof payload.error === 'string' ? payload.error : 'No se pudo registrar el pago')
      }
      setRecibo(null)
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo registrar el pago')
    } finally {
      setEnviando(false)
    }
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
      {mia?.pagoPendiente && (
        <p>El pago quedó registrado. Espera a que se valide el recibo.</p>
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
            <button type="submit" disabled={enviando || !recibo || !idPlan}>Pagar</button>
          )}
        </form>
      )}
      {!mia && error && <p className="down">{error}</p>}
      {onSalir && (
        <button type="button" className="ghost" onClick={onSalir}>Salir</button>
      )}
    </section>
  )
}
