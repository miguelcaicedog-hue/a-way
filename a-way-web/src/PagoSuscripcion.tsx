import { useEffect, useState, type FormEvent } from 'react'
import { api, encabezadoLiga, fetchAutorizado } from './api'
import { FechaCampo } from './Fecha'
import { puedeFuncionalidad } from './funcionalidades'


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
  reciboNombre: string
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

function claseEstadoPago(estado: string) {
  if (estado === 'VALIDADO') return 'pago-estado validado'
  if (estado === 'RECHAZADO') return 'pago-estado rechazado'
  return 'pago-estado pendiente'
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

function fechaDia(valor: string) {
  if (!valor) return ''
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return valor.slice(0, 10)
  return fecha.toLocaleDateString('en-CA', { timeZone: 'America/Guayaquil' })
}

function estadoLiga(mia: Mia) {
  if (mia.pagoPendiente) return { texto: 'Pago en revisión', clase: 'pago-estado pendiente' }
  if (mia.ligaVencida) return { texto: 'Liga vencida', clase: 'pago-estado rechazado' }
  if (mia.motivoRechazo) return { texto: 'Recibo rechazado', clase: 'pago-estado rechazado' }
  return { texto: 'Liga vigente', clase: 'pago-estado validado' }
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
  const [filtroComprobante, setFiltroComprobante] = useState('')
  const [filtroFechaDesde, setFiltroFechaDesde] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('')
  const [reciboVista, setReciboVista] = useState<{ url: string; tipo: string; nombre: string } | null>(null)

  function cargar(planActual = idPlan) {
    return Promise.all([
      api<Mia>('/api/suscripciones/mia'),
      api<PlanPublico[]>('/api/suscripciones/planes').catch(() => [] as PlanPublico[]),
      api<HistorialPago[]>('/api/suscripciones/mia/pagos').catch(() => [] as HistorialPago[]),
    ]).then(([actual, catalogo, pagos]) => {
      setMia(actual)
      setPlanes(catalogo)
      setHistorial(pagos)
      const elegido = planActual || catalogo[0]?.id || actual.idPlanSuscripcion
      setIdPlan(elegido)
      const pendiente = pagos.find((pago) => pago.estadoPago === 'PENDIENTE')
      if (actual.pagoPendiente && pendiente) {
        setNumeroComprobante((valor) => valor || pendiente.numeroComprobante)
        setMontoDeclarado((valor) => valor || precioTexto(pendiente.montoDeclarado))
        return
      }
      const plan = catalogo.find((item) => item.id === elegido)
      if (plan) {
        setMontoDeclarado((valor) => valor || precioTexto(plan.precio))
      }
    })
  }

  useEffect(() => {
    cargar().catch((reason: Error) => setError(reason.message))
  }, [])

  useEffect(() => {
    return () => {
      if (reciboVista) URL.revokeObjectURL(reciboVista.url)
    }
  }, [reciboVista])

  function cerrarRecibo() {
    setReciboVista((actual) => {
      if (actual) URL.revokeObjectURL(actual.url)
      return null
    })
  }

  async function verRecibo(pago: HistorialPago) {
    setError(null)
    try {
      const response = await fetchAutorizado(`/api/suscripciones/mia/pagos/${pago.id}/recibo`, {
        credentials: 'include',
        headers: encabezadoLiga(),
      })
      if (!response.ok) {
        const body = await response.json().catch(() => ({ error: 'No se pudo abrir el recibo' }))
        throw new Error(typeof body.error === 'string' ? body.error : 'No se pudo abrir el recibo')
      }
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      setReciboVista((actual) => {
        if (actual) URL.revokeObjectURL(actual.url)
        return { url, tipo: blob.type || 'application/octet-stream', nombre: 'Recibo' }
      })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo abrir el recibo')
    }
  }

  function elegirPlan(plan: PlanPublico) {
    setIdPlan(plan.id)
    setMontoDeclarado(precioTexto(plan.precio))
  }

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
      const response = await fetchAutorizado(ruta, {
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
  const estado = mia ? estadoLiga(mia) : null
  const puedeEnviar = Boolean(recibo && numeroComprobante.trim() && montoDeclarado.trim())
  const historialVisible = historial.filter((pago) => {
    const comprobante = filtroComprobante.trim().toLocaleLowerCase('es')
    if (comprobante && !(pago.numeroComprobante || '').toLocaleLowerCase('es').includes(comprobante)) {
      return false
    }
    if (filtroFechaDesde && fechaDia(pago.fechaCreacion) < filtroFechaDesde) {
      return false
    }
    if (filtroEstado && pago.estadoPago !== filtroEstado) {
      return false
    }
    return true
  })

  return (
    <section className="catalog nuevo-pago">
      {mia && estado && (
        <section className="nuevo-pago-resumen" aria-label="Estado de la suscripción">
          <div>
            <span>Liga</span>
            <strong>{mia.nombreLiga}</strong>
          </div>
          <div>
            <span>Plan actual</span>
            <strong>{mia.nombrePlan}</strong>
          </div>
          <div>
            <span>Vigencia hasta</span>
            <strong>{fechaTexto(mia.validUntil) || 'Sin fecha'}</strong>
          </div>
          <div>
            <span>Estado</span>
            <strong className={estado.clase}>{estado.texto}</strong>
          </div>
        </section>
      )}

      {mia?.motivoRechazo && !mia.pagoPendiente && (
        <p className="nuevo-pago-aviso rechazo">
          El último recibo fue rechazado. Motivo: {mia.motivoRechazo}. Puedes registrar un nuevo pago.
        </p>
      )}

      {mia?.pagoPendiente && (
        <section className="nuevo-pago-panel">
          <h2>Pago en revisión</h2>
          <p>El recibo ya quedó registrado. El master lo revisará y te avisará por correo.</p>
          <form onSubmit={(event) => void reemplazar(event)}>
            <p>Si el archivo, el comprobante o el monto no son correctos, corrígelos mientras el pago sigue pendiente.</p>
            <div className="nuevo-pago-campos">
              <label>
                Número de comprobante
                <input value={numeroComprobante} maxLength={80} onChange={(event) => setNumeroComprobante(event.target.value)} />
              </label>
              <label>
                Monto declarado
                <input value={montoDeclarado} inputMode="decimal" onChange={(event) => setMontoDeclarado(event.target.value)} />
              </label>
            </div>
            <label className="nuevo-pago-archivo">
              Recibo de la transferencia
              <input
                type="file"
                accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                onChange={(event) => setRecibo(event.target.files?.[0] ?? null)}
              />
              <span>{recibo ? recibo.name : 'PDF, JPG o PNG. Máximo 10 MB.'}</span>
            </label>
            {error && <p className="down">{error}</p>}
            {puedeFuncionalidad('pago-suscripcion:reemplazar') && (
              <button type="submit" disabled={enviando || !puedeEnviar}>
                {enviando ? 'Enviando…' : 'Reemplazar recibo'}
              </button>
            )}
          </form>
        </section>
      )}

      {mia && !mia.pagoPendiente && (
        <form className="nuevo-pago-panel" onSubmit={(event) => void pagar(event)}>
          <h2>Registrar transferencia</h2>
          <p>Elige el plan, transfiere el valor y adjunta el comprobante. El pago queda pendiente hasta que el master lo valide.</p>

          <fieldset className="nuevo-pago-paso">
            <legend>1. Elige el plan</legend>
            {planes.length === 0 && <p>No hay planes activos.</p>}
            <div className="nuevo-pago-planes">
              {planes.map((plan) => (
                <label key={plan.id} className={idPlan === plan.id ? 'nuevo-pago-plan elegido' : 'nuevo-pago-plan'}>
                  <input
                    type="radio"
                    name="plan"
                    value={plan.id}
                    checked={idPlan === plan.id}
                    onChange={() => elegirPlan(plan)}
                  />
                  <span className="nuevo-pago-plan-nombre">{plan.nombre}</span>
                  <span className="nuevo-pago-plan-periodo">{etiquetaPeriodo(plan.periodoVigencia)}</span>
                  <strong>{precioTexto(plan.precio)}</strong>
                </label>
              ))}
            </div>
          </fieldset>

          <fieldset className="nuevo-pago-paso">
            <legend>2. Datos de la transferencia</legend>
            <p className="nuevo-pago-ayuda">Método de pago: transferencia. Declara el mismo número y monto que aparecen en el recibo.</p>
            <div className="nuevo-pago-campos">
              <label>
                Número de comprobante
                <input
                  value={numeroComprobante}
                  maxLength={80}
                  placeholder="Ej. 00123456"
                  onChange={(event) => setNumeroComprobante(event.target.value)}
                />
              </label>
              <label>
                Monto declarado
                <input
                  value={montoDeclarado}
                  inputMode="decimal"
                  placeholder={planElegido ? precioTexto(planElegido.precio) : '0.00'}
                  onChange={(event) => setMontoDeclarado(event.target.value)}
                />
              </label>
            </div>
            {planElegido && Number(montoDeclarado.replace(',', '.')) !== Number(planElegido.precio) && montoDeclarado.trim() !== '' && (
              <p className="nuevo-pago-aviso">El monto declarado no coincide con el precio del plan. El master lo revisará al validar.</p>
            )}
          </fieldset>

          <fieldset className="nuevo-pago-paso">
            <legend>3. Adjunta el recibo</legend>
            <label className="nuevo-pago-archivo">
              Recibo de la transferencia
              <input
                type="file"
                accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png"
                onChange={(event) => setRecibo(event.target.files?.[0] ?? null)}
              />
              <span>{recibo ? recibo.name : 'PDF, JPG o PNG. Máximo 10 MB.'}</span>
            </label>
          </fieldset>

          {planElegido && (
            <p className="nuevo-pago-total">
              Vas a pagar {planElegido.nombre} · {etiquetaPeriodo(planElegido.periodoVigencia)} · {precioTexto(planElegido.precio)}
            </p>
          )}
          {error && <p className="down">{error}</p>}
          {puedeFuncionalidad('pago-suscripcion:pagar') && (
            <button type="submit" disabled={enviando || !puedeEnviar || !idPlan}>
              {enviando ? 'Enviando…' : 'Pagar'}
            </button>
          )}
        </form>
      )}

      {mia && (
        <section className="nuevo-pago-panel">
          <h2>Historial de pagos</h2>
          <div className="pagos-filtros">
            <label>
              Número de comprobante
              <input value={filtroComprobante} onChange={(event) => setFiltroComprobante(event.target.value)} />
            </label>
            <label>
              Fecha desde
              <FechaCampo
                value={filtroFechaDesde || null}
                onChange={(fecha) => setFiltroFechaDesde(fecha ?? '')}
                ariaLabel="Fecha desde"
              />
            </label>
            <label>
              Estado
              <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
                <option value="">Todos</option>
                <option value="PENDIENTE">Pendiente</option>
                <option value="VALIDADO">Validado</option>
                <option value="RECHAZADO">Rechazado</option>
              </select>
            </label>
          </div>
          {historial.length === 0 ? (
            <p>Todavía no hay pagos registrados.</p>
          ) : historialVisible.length === 0 ? (
            <p>No hay pagos con esos filtros.</p>
          ) : (
            <div className="nuevo-pago-historial">
              {historialVisible.map((pago) => (
                <article key={pago.id} className="nuevo-pago-historial-item">
                  <header>
                    <strong>{pago.nombrePlan}</strong>
                    <span className={claseEstadoPago(pago.estadoPago)}>{etiquetaEstadoPago(pago.estadoPago)}</span>
                  </header>
                  <dl>
                    <div><dt>Fecha</dt><dd>{fechaHoraTexto(pago.fechaCreacion)}</dd></div>
                    <div><dt>Periodo</dt><dd>{etiquetaPeriodo(pago.periodoVigencia)}</dd></div>
                    <div><dt>Precio</dt><dd>{precioTexto(pago.precio)}</dd></div>
                    <div>
                      <dt>Comprobante</dt>
                      <dd className="comprobante-linea">
                        <span>{pago.numeroComprobante || '—'}</span>
                        {pago.reciboNombre && (
                          <button type="button" className="icono-lupa" aria-label="Ver recibo" onClick={() => void verRecibo(pago)}>
                            <svg viewBox="0 0 24 24" aria-hidden="true">
                              <circle cx="11" cy="11" r="6.5" />
                              <path d="m16 16 4.5 4.5" />
                            </svg>
                          </button>
                        )}
                      </dd>
                    </div>
                    <div><dt>Monto declarado en pago</dt><dd>{precioTexto(pago.montoDeclarado)}</dd></div>
                    {pago.motivoRechazo && (
                      <div><dt>Motivo</dt><dd>{pago.motivoRechazo}</dd></div>
                    )}
                  </dl>
                </article>
              ))}
            </div>
          )}
        </section>
      )}

      {reciboVista && (
        <div className="modal-fondo" role="presentation" onClick={cerrarRecibo}>
          <div className="modal recibo-suscripcion" role="dialog" aria-modal="true" aria-labelledby="recibo-pago-titulo" onClick={(event) => event.stopPropagation()}>
            <h2 id="recibo-pago-titulo">Recibo</h2>
            {reciboVista.tipo.startsWith('image/') ? (
              <img src={reciboVista.url} alt="Recibo" />
            ) : (
              <iframe title="Recibo" src={reciboVista.url} />
            )}
            <button type="button" className="ghost" onClick={cerrarRecibo}>Cerrar</button>
          </div>
        </div>
      )}

      {!mia && !error && <p>Cargando la suscripción…</p>}
      {!mia && error && <p className="down">{error}</p>}
      {onSalir && (
        <button type="button" className="ghost" onClick={onSalir}>Salir</button>
      )}
    </section>
  )
}
