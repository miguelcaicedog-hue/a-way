import { useState, type FormEvent } from 'react'
import { api } from './api'

type Profile = {
  master: boolean
}

type Fila = {
  idPago: string
  idSuscripcion: string
  fechaCreacion: string
  nombreLiga: string
  nombrePlan: string
  periodoVigencia: string
  precio: number
  montoDeclarado: number
  numeroComprobante: string
  estadoPago: string
  motivoRechazo: string
}

type Reporte = {
  pagos: Fila[]
  cantidad: number
  totalValidado: number
}

const PERIODOS = [
  { id: 'MENSUAL', label: 'Mensual' },
  { id: 'TRIMESTRAL', label: 'Trimestral' },
  { id: 'SEMESTRAL', label: 'Semestral' },
  { id: 'ANUAL', label: 'Anual' },
]

function etiquetaPeriodo(periodo: string) {
  return PERIODOS.find((item) => item.id === periodo)?.label ?? periodo
}

function precioTexto(valor: number) {
  return Number(valor ?? 0).toFixed(2)
}

function fechaTexto(valor: string) {
  if (!valor) return ''
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return valor
  return fecha.toLocaleString('es-EC', { timeZone: 'America/Guayaquil' })
}

function etiquetaEstado(estado: string) {
  if (estado === 'VALIDADO') return 'Validado'
  if (estado === 'RECHAZADO') return 'Rechazado'
  return 'Pendiente'
}

export function ReportePagosScreen({ profile }: { profile: Profile }) {
  const [desde, setDesde] = useState('')
  const [hasta, setHasta] = useState('')
  const [nombreLiga, setNombreLiga] = useState('')
  const [estado, setEstado] = useState('TODOS')
  const [periodo, setPeriodo] = useState('TODOS')
  const [reporte, setReporte] = useState<Reporte | null>(null)
  const [error, setError] = useState<string | null>(null)

  async function consultar(event?: FormEvent) {
    event?.preventDefault()
    setError(null)
    const params = new URLSearchParams()
    if (desde) params.set('desde', desde)
    if (hasta) params.set('hasta', hasta)
    if (nombreLiga.trim()) params.set('nombreLiga', nombreLiga.trim())
    if (estado) params.set('estado', estado)
    if (periodo) params.set('periodo', periodo)
    try {
      const body = await api<Reporte>(`/api/suscripciones/reporte-pagos?${params.toString()}`)
      setReporte({
        pagos: Array.isArray(body.pagos) ? body.pagos : [],
        cantidad: Number(body.cantidad ?? 0),
        totalValidado: Number(body.totalValidado ?? 0),
      })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo consultar el reporte')
    }
  }

  if (!profile.master) {
    return <p>Solo el master consulta el reporte de pagos.</p>
  }

  return (
    <section className="catalog">
      <form className="filtros" onSubmit={(event) => void consultar(event)}>
        <label>
          Desde
          <input type="date" value={desde} onChange={(event) => setDesde(event.target.value)} />
        </label>
        <label>
          Hasta
          <input type="date" value={hasta} onChange={(event) => setHasta(event.target.value)} />
        </label>
        <label>
          Liga
          <input value={nombreLiga} onChange={(event) => setNombreLiga(event.target.value)} />
        </label>
        <label>
          Estado
          <select value={estado} onChange={(event) => setEstado(event.target.value)}>
            <option value="TODOS">Todos</option>
            <option value="PENDIENTE">Pendiente</option>
            <option value="VALIDADO">Validado</option>
            <option value="RECHAZADO">Rechazado</option>
          </select>
        </label>
        <label>
          Periodo
          <select value={periodo} onChange={(event) => setPeriodo(event.target.value)}>
            <option value="TODOS">Todos</option>
            {PERIODOS.map((item) => (
              <option key={item.id} value={item.id}>{item.label}</option>
            ))}
          </select>
        </label>
        <button type="submit">Consultar</button>
      </form>
      {error && <p className="down">{error}</p>}
      {reporte && (
        <>
          <p>Pagos: {reporte.cantidad}. Total validado: {precioTexto(reporte.totalValidado)}</p>
          <table>
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Liga</th>
                <th>Plan</th>
                <th>Periodo</th>
                <th>Precio</th>
                <th>Monto declarado</th>
                <th>Comprobante</th>
                <th>Estado</th>
                <th>Motivo</th>
              </tr>
            </thead>
            <tbody>
              {reporte.pagos.map((fila) => (
                <tr key={fila.idPago}>
                  <td>{fechaTexto(fila.fechaCreacion)}</td>
                  <td>{fila.nombreLiga}</td>
                  <td>{fila.nombrePlan}</td>
                  <td>{etiquetaPeriodo(fila.periodoVigencia)}</td>
                  <td>{precioTexto(fila.precio)}</td>
                  <td>{precioTexto(fila.montoDeclarado)}</td>
                  <td>{fila.numeroComprobante}</td>
                  <td>{etiquetaEstado(fila.estadoPago)}</td>
                  <td>{fila.motivoRechazo}</td>
                </tr>
              ))}
              {reporte.pagos.length === 0 && <tr><td colSpan={9}>No hay pagos.</td></tr>}
            </tbody>
          </table>
        </>
      )}
    </section>
  )
}
