import { useEffect, useState, type FormEvent } from 'react'
import { api, fetchAutorizado } from './api'
import { FechaCampo } from './Fecha'
import { puedeFuncionalidad } from './funcionalidades'


type Profile = {
  master: boolean
}

type Plan = {
  id: string
  nombre: string
  periodoVigencia: string
  precio: number
  estado: string
}

type Pago = {
  id: string
  idPlanSuscripcion: string
  metodoPago: string
  precio: number
  periodoVigencia: string
  reciboTipo: string
  reciboNombre: string
  numeroComprobante: string
  montoDeclarado: number
  reciboValidado: boolean
  fechaValidacion: string
  usuarioValidacion: string
  vigenciaAmpliada: boolean
  fechaAmpliacion: string
  reciboRechazado: boolean
  motivoRechazo: string
  fechaRechazo: string
  usuarioRechazo: string
  fechaCreacion: string
  estado: string
}

type Suscripcion = {
  id: string
  idPlanSuscripcion: string
  nombres: string
  cedula: string
  correo: string
  telefono: string
  nombreLiga: string
  nombreUsuario: string
  periodoVigencia: string
  precio: number
  metodoPago: string
  reciboTipo: string
  reciboNombre: string
  numeroComprobante: string
  montoDeclarado: number
  idUsuario: string
  idLiga: string
  reciboValidado: boolean
  fechaValidacion: string
  usuarioValidacion: string
  vigenciaAmpliada: boolean
  fechaAmpliacion: string
  reciboRechazado: boolean
  motivoRechazo: string
  fechaRechazo: string
  usuarioRechazo: string
  fechaCreacion: string
  fechaModificacion: string
  usuarioCreacion: string
  usuarioModificacion: string
  estado: string
  validUntil: string
  pagos: Pago[]
}

type ReciboVista = {
  url: string
  tipo: string
  nombre: string
}

const PERIODOS = [
  { id: 'MENSUAL', label: 'Mensual' },
  { id: 'TRIMESTRAL', label: 'Trimestral' },
  { id: 'SEMESTRAL', label: 'Semestral' },
  { id: 'ANUAL', label: 'Anual' },
]

function texto(valor: unknown) {
  return typeof valor === 'string' ? valor : valor == null ? '' : String(valor)
}

function bandera(valor: unknown) {
  return valor === true || valor === 'true' || valor === 'S' || valor === 'SI' || valor === 1
}

function etiquetaPeriodo(periodo: string) {
  return PERIODOS.find((item) => item.id === periodo)?.label ?? periodo
}

function precioTexto(valor: number) {
  return Number(valor ?? 0).toFixed(2)
}

function etiquetaEstado(estado: string) {
  if (estado === 'PENDIENTE') return 'Pendiente'
  if (estado === 'INACTIVO') return 'Inactivo'
  if (estado === 'ELIMINADO') return 'Eliminado'
  return estado ? 'Activo' : ''
}

function claseEstado(estado: string) {
  if (estado === 'PENDIENTE') return 'pago-estado pendiente'
  if (estado === 'INACTIVO' || estado === 'ELIMINADO') return 'pago-estado rechazado'
  return 'pago-estado validado'
}

function estadoPago(pago: Pago) {
  if (pago.reciboRechazado) return { texto: 'Rechazado', clase: 'pago-estado rechazado', codigo: 'RECHAZADO' }
  if (pago.reciboValidado) return { texto: 'Validado', clase: 'pago-estado validado', codigo: 'VALIDADO' }
  return { texto: 'Pendiente', clase: 'pago-estado pendiente', codigo: 'PENDIENTE' }
}

function fechaDia(valor: string) {
  if (!valor) return ''
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return valor.slice(0, 10)
  return fecha.toLocaleDateString('en-CA', { timeZone: 'America/Guayaquil' })
}

function pagoPendienteRevision(pago: Pago) {
  return !pago.reciboValidado && !pago.reciboRechazado
}

function idPagoInicial(pagos: Pago[]) {
  return pagos.find(pagoPendienteRevision)?.id ?? ''
}

function dato(valor: string) {
  return valor.trim() ? valor : '—'
}

function fechaUltimoPago(pagos: Pago[]) {
  return pagos.reduce((ultima, pago) => {
    if (!pago.fechaCreacion) return ultima
    if (!ultima) return pago.fechaCreacion
    return new Date(pago.fechaCreacion).getTime() > new Date(ultima).getTime()
      ? pago.fechaCreacion
      : ultima
  }, '')
}

function fechaTexto(valor: string) {
  if (!valor) return ''
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return valor
  return fecha.toLocaleString('es-EC', { timeZone: 'America/Guayaquil' })
}

function fechaVigenciaTexto(valor: string) {
  if (!valor) return ''
  const fecha = new Date(`${valor}T00:00:00`)
  if (Number.isNaN(fecha.getTime())) return valor
  return fecha.toLocaleDateString('es-EC', { timeZone: 'America/Guayaquil' })
}

function normalizarPago(row: Record<string, unknown>): Pago {
  return {
    id: texto(row.id),
    idPlanSuscripcion: texto(row.idPlanSuscripcion),
    metodoPago: texto(row.metodoPago) || 'TRANSFERENCIA',
    precio: Number(row.precio ?? 0),
    periodoVigencia: texto(row.periodoVigencia),
    reciboTipo: texto(row.reciboTipo),
    reciboNombre: texto(row.reciboNombre),
    numeroComprobante: texto(row.numeroComprobante),
    montoDeclarado: Number(row.montoDeclarado ?? 0),
    reciboValidado: bandera(row.reciboValidado),
    fechaValidacion: texto(row.fechaValidacion),
    usuarioValidacion: texto(row.usuarioValidacion),
    vigenciaAmpliada: bandera(row.vigenciaAmpliada),
    fechaAmpliacion: texto(row.fechaAmpliacion),
    reciboRechazado: bandera(row.reciboRechazado),
    motivoRechazo: texto(row.motivoRechazo),
    fechaRechazo: texto(row.fechaRechazo),
    usuarioRechazo: texto(row.usuarioRechazo),
    fechaCreacion: texto(row.fechaCreacion),
    estado: texto(row.estado) || 'ACTIVO',
  }
}

function normalizar(row: Record<string, unknown>): Suscripcion {
  const pagos = Array.isArray(row.pagos)
    ? row.pagos.map((item) => normalizarPago((item ?? {}) as Record<string, unknown>))
    : []
  return {
    id: texto(row.id),
    nombres: texto(row.nombres ?? row.displayName),
    cedula: texto(row.cedula),
    correo: texto(row.correo ?? row.email),
    telefono: texto(row.telefono),
    nombreLiga: texto(row.nombreLiga ?? row.liga),
    idPlanSuscripcion: texto(row.idPlanSuscripcion),
    nombreUsuario: texto(row.nombreUsuario ?? row.username),
    periodoVigencia: texto(row.periodoVigencia),
    precio: Number(row.precio ?? 0),
    metodoPago: texto(row.metodoPago) || 'TRANSFERENCIA',
    reciboTipo: texto(row.reciboTipo),
    reciboNombre: texto(row.reciboNombre),
    numeroComprobante: texto(row.numeroComprobante),
    montoDeclarado: Number(row.montoDeclarado ?? 0),
    idUsuario: texto(row.idUsuario),
    idLiga: texto(row.idLiga),
    reciboValidado: bandera(row.reciboValidado),
    fechaValidacion: texto(row.fechaValidacion),
    usuarioValidacion: texto(row.usuarioValidacion),
    vigenciaAmpliada: bandera(row.vigenciaAmpliada),
    fechaAmpliacion: texto(row.fechaAmpliacion),
    reciboRechazado: bandera(row.reciboRechazado),
    motivoRechazo: texto(row.motivoRechazo),
    fechaRechazo: texto(row.fechaRechazo),
    usuarioRechazo: texto(row.usuarioRechazo),
    fechaCreacion: texto(row.fechaCreacion),
    fechaModificacion: texto(row.fechaModificacion),
    usuarioCreacion: texto(row.usuarioCreacion),
    usuarioModificacion: texto(row.usuarioModificacion),
    estado: texto(row.estado) || 'PENDIENTE',
    validUntil: texto(row.validUntil),
    pagos,
  }
}

export function ValidarSuscripcionesScreen({
  profile,
  idSuscripcionInicial,
  onPendientesCambio,
}: {
  profile: Profile
  idSuscripcionInicial?: string
  onPendientesCambio?: () => void
}) {
  const [rows, setRows] = useState<Suscripcion[]>([])
  const [planes, setPlanes] = useState<Record<string, string>>({})
  const [filtroLiga, setFiltroLiga] = useState('')
  const [filtroCedula, setFiltroCedula] = useState('')
  const [filtroCorreo, setFiltroCorreo] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('TODOS')
  const [error, setError] = useState<string | null>(null)
  const [ocupadoId, setOcupadoId] = useState<string | null>(null)
  const [detalle, setDetalle] = useState<Suscripcion | null>(null)
  const [recibo, setRecibo] = useState<ReciboVista | null>(null)
  const [rechazoPagoId, setRechazoPagoId] = useState('')
  const [motivoRechazo, setMotivoRechazo] = useState('')
  const [errorRechazo, setErrorRechazo] = useState<string | null>(null)
  const [idPagoSeleccionado, setIdPagoSeleccionado] = useState('')
  const [filtroComprobantePago, setFiltroComprobantePago] = useState('')
  const [filtroFechaDesdePago, setFiltroFechaDesdePago] = useState('')
  const [filtroEstadoPago, setFiltroEstadoPago] = useState('')
  const [catalogoPlanes, setCatalogoPlanes] = useState<Plan[]>([])
  const [registrandoPago, setRegistrandoPago] = useState(false)
  const [metodoPago, setMetodoPago] = useState('EFECTIVO')
  const [idPlanPago, setIdPlanPago] = useState('')
  const [montoPago, setMontoPago] = useState('')
  const [comprobantePago, setComprobantePago] = useState('')
  const [reciboPago, setReciboPago] = useState<File | null>(null)
  const [errorPago, setErrorPago] = useState<string | null>(null)

  function url(liga: string, cedula: string, correo: string, estado: string) {
    const params = new URLSearchParams()
    if (liga.trim()) params.set('nombreLiga', liga.trim())
    if (cedula.trim()) params.set('cedula', cedula.trim())
    if (correo.trim()) params.set('correo', correo.trim())
    params.set('estado', estado || 'TODOS')
    return `/api/suscripciones?${params.toString()}`
  }

  function cargar(liga = filtroLiga, cedula = filtroCedula, correo = filtroCorreo, estado = filtroEstado) {
    return Promise.all([
      api<unknown>(url(liga, cedula, correo, estado)),
      api<unknown>('/api/planes-suscripcion').catch(() => []),
    ]).then(([body, catalogo]) => {
      const lista = Array.isArray(body) ? body : []
      const siguientes = lista.map((item) => normalizar((item ?? {}) as Record<string, unknown>))
      setRows(siguientes)
      const planesCatalogo = Array.isArray(catalogo) ? catalogo : []
      const nombres: Record<string, string> = {}
      const activos: Plan[] = []
      for (const item of planesCatalogo) {
        const plan = (item ?? {}) as Record<string, unknown>
        const id = texto(plan.id)
        const nombre = texto(plan.nombre)
        nombres[id] = nombre
        const estado = texto(plan.estado)
        if (!estado || estado === 'ACTIVO') {
          activos.push({
            id,
            nombre,
            periodoVigencia: texto(plan.periodoVigencia),
            precio: Number(plan.precio ?? 0),
            estado: estado || 'ACTIVO',
          })
        }
      }
      setPlanes(nombres)
      setCatalogoPlanes(activos)
      setDetalle((actual) => {
        if (!actual) return actual
        return siguientes.find((item) => item.id === actual.id) ?? actual
      })
    })
  }

  useEffect(() => {
    if (!profile.master) {
      setRows([])
      return
    }
    cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      .then(() => {
        if (!idSuscripcionInicial) {
          return undefined
        }
        return api<Record<string, unknown>>(`/api/suscripciones/${idSuscripcionInicial}`).then((body) => {
          const siguiente = normalizar(body ?? {})
          setDetalle(siguiente)
          setIdPagoSeleccionado(idPagoInicial(siguiente.pagos))
        })
      })
      .catch((reason: Error) => setError(reason.message))
  }, [profile.master, idSuscripcionInicial])

  useEffect(() => {
    return () => {
      if (recibo) URL.revokeObjectURL(recibo.url)
    }
  }, [recibo])

  function consultar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado).catch((reason: Error) => setError(reason.message))
  }

  function cerrarRecibo() {
    setRecibo((actual) => {
      if (actual) URL.revokeObjectURL(actual.url)
      return null
    })
  }

  async function abrirRecibo(ruta: string, tipo: string, nombre: string) {
    setError(null)
    try {
      const response = await fetchAutorizado(ruta, { credentials: 'include' })
      if (!response.ok) {
        const body = await response.json().catch(() => ({ error: 'No se pudo abrir el recibo' }))
        throw new Error(typeof body.error === 'string' ? body.error : 'No se pudo abrir el recibo')
      }
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      setRecibo((actual) => {
        if (actual) URL.revokeObjectURL(actual.url)
        return { url, tipo: blob.type || tipo, nombre: nombre || 'Recibo' }
      })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo abrir el recibo')
    }
  }

  async function verReciboPago(row: Suscripcion, pago: Pago) {
    await abrirRecibo(`/api/suscripciones/${row.id}/pagos/${pago.id}/recibo`, pago.reciboTipo, pago.reciboNombre)
  }

  async function verDetalle(row: Suscripcion, reiniciarFiltros = false) {
    setError(null)
    setErrorRechazo(null)
    if (reiniciarFiltros) {
      setFiltroComprobantePago('')
      setFiltroFechaDesdePago('')
      setFiltroEstadoPago('')
    }
    try {
      const body = await api<Record<string, unknown>>(`/api/suscripciones/${row.id}`)
      const siguiente = normalizar(body ?? {})
      setDetalle(siguiente)
      setIdPagoSeleccionado((actual) => (
        siguiente.pagos.some((pago) => pago.id === actual) ? actual : idPagoInicial(siguiente.pagos)
      ))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo abrir el detalle')
    }
  }

  async function validar(row: Suscripcion, idPago: string) {
    setError(null)
    setIdPagoSeleccionado(idPago)
    setOcupadoId(row.id)
    try {
      await api(`/api/suscripciones/${row.id}/pagos/${idPago}/validar`, { method: 'POST' })
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      onPendientesCambio?.()
      if (detalle?.id === row.id) await verDetalle(row)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo validar el recibo')
    } finally {
      setOcupadoId(null)
    }
  }

  function abrirRegistroPago() {
    setMetodoPago('EFECTIVO')
    setIdPlanPago('')
    setMontoPago('')
    setComprobantePago('')
    setReciboPago(null)
    setErrorPago(null)
    setRegistrandoPago(true)
  }

  function cerrarRegistroPago() {
    if (ocupadoId) {
      return
    }
    setRegistrandoPago(false)
    setErrorPago(null)
  }

  async function registrarPago(event: FormEvent) {
    event.preventDefault()
    if (!detalle) {
      return
    }
    if (!idPlanPago) {
      setErrorPago('Selecciona un plan')
      return
    }
    if (!montoPago.trim()) {
      setErrorPago('El monto declarado es obligatorio')
      return
    }
    if (metodoPago === 'TRANSFERENCIA' && (!comprobantePago.trim() || !reciboPago)) {
      setErrorPago('El número de comprobante y el recibo son obligatorios')
      return
    }
    setErrorPago(null)
    setOcupadoId(detalle.id)
    try {
      const body = new FormData()
      body.append('idPlanSuscripcion', idPlanPago)
      body.append('metodoPago', metodoPago)
      body.append('montoDeclarado', montoPago.trim().replace(',', '.'))
      if (metodoPago === 'TRANSFERENCIA') {
        body.append('numeroComprobante', comprobantePago.trim())
        if (reciboPago) {
          body.append('recibo', reciboPago)
        }
      }
      const response = await fetchAutorizado(`/api/suscripciones/${detalle.id}/pagos`, {
        method: 'POST',
        body,
      })
      const payload = await response.json().catch(() => ({})) as { error?: string }
      if (!response.ok) {
        throw new Error(typeof payload.error === 'string' ? payload.error : 'No se pudo registrar el pago')
      }
      setRegistrandoPago(false)
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      onPendientesCambio?.()
      await verDetalle(detalle)
    } catch (reason) {
      setErrorPago(reason instanceof Error ? reason.message : 'No se pudo registrar el pago')
    } finally {
      setOcupadoId(null)
    }
  }

  function abrirRechazo(idPago: string) {
    setIdPagoSeleccionado(idPago)
    setRechazoPagoId(idPago)
    setMotivoRechazo('')
    setErrorRechazo(null)
    setError(null)
  }

  function cerrarRechazo() {
    setRechazoPagoId('')
    setMotivoRechazo('')
    setErrorRechazo(null)
  }

  async function rechazar(row: Suscripcion, idPago: string) {
    setError(null)
    setErrorRechazo(null)
    setIdPagoSeleccionado(idPago)
    const motivo = motivoRechazo.trim()
    if (!motivo) {
      setErrorRechazo('El motivo del rechazo es obligatorio')
      return
    }
    setOcupadoId(row.id)
    try {
      await api(`/api/suscripciones/${row.id}/pagos/${idPago}/rechazar`, {
        method: 'POST',
        body: JSON.stringify({ motivo }),
      })
      cerrarRechazo()
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      onPendientesCambio?.()
      if (detalle?.id === row.id) await verDetalle(row)
    } catch (reason) {
      setErrorRechazo(reason instanceof Error ? reason.message : 'No se pudo rechazar el recibo')
    } finally {
      setOcupadoId(null)
    }
  }

  async function ampliar(row: Suscripcion) {
    setError(null)
    setOcupadoId(row.id)
    try {
      await api(`/api/suscripciones/${row.id}/ampliar`, { method: 'POST' })
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      if (detalle?.id === row.id) await verDetalle(row)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo ampliar la vigencia')
    } finally {
      setOcupadoId(null)
    }
  }

  async function inactivar(row: Suscripcion) {
    setError(null)
    setOcupadoId(row.id)
    try {
      await api(`/api/suscripciones/${row.id}/inactivar`, { method: 'POST' })
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      if (detalle?.id === row.id) await verDetalle(row)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar la suscripción')
    } finally {
      setOcupadoId(null)
    }
  }

  async function activar(row: Suscripcion) {
    setError(null)
    setOcupadoId(row.id)
    try {
      await api(`/api/suscripciones/${row.id}/activar`, { method: 'POST' })
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
      if (detalle?.id === row.id) await verDetalle(row)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo activar la suscripción')
    } finally {
      setOcupadoId(null)
    }
  }

  if (!profile.master) {
    return <p>Solo el master valida las suscripciones.</p>
  }

  const nombrePlan = (row: Suscripcion) => planes[row.idPlanSuscripcion] || row.periodoVigencia
  const suscripcionRevisable = Boolean(detalle && (detalle.estado === 'PENDIENTE' || detalle.estado === 'ACTIVO'))
  const pagosVisibles = (detalle?.pagos ?? []).filter((pago) => {
    const comprobante = filtroComprobantePago.trim().toLocaleLowerCase('es')
    if (comprobante && !pago.numeroComprobante.toLocaleLowerCase('es').includes(comprobante)) {
      return false
    }
    if (filtroFechaDesdePago && fechaDia(pago.fechaCreacion) < filtroFechaDesdePago) {
      return false
    }
    if (filtroEstadoPago && estadoPago(pago).codigo !== filtroEstadoPago) {
      return false
    }
    return true
  })

  return (
    <section className="catalog">
      <form className="filtros" onSubmit={consultar}>
        <label>
          Liga
          <input value={filtroLiga} onChange={(event) => setFiltroLiga(event.target.value)} />
        </label>
        <label>
          Cédula
          <input value={filtroCedula} onChange={(event) => setFiltroCedula(event.target.value)} />
        </label>
        <label>
          Correo
          <input value={filtroCorreo} onChange={(event) => setFiltroCorreo(event.target.value)} />
        </label>
        <label>
          Estado
          <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
            <option value="PENDIENTE">Pendiente</option>
            <option value="VALIDADO">Validado</option>
            <option value="TODOS">Todos</option>
          </select>
        </label>
        <button type="submit">Consultar</button>
      </form>
      {error && <p className="down">{error}</p>}
      <table>
        <thead>
          <tr>
            <th>Liga</th>
            <th>Correo</th>
            <th>Teléfono</th>
            <th>Plan</th>
            <th>Fecha de suscripción</th>
            <th>Fecha de vigencia</th>
            <th>Estado</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>{row.nombreLiga}</td>
              <td>{row.correo}</td>
              <td>{row.telefono || '—'}</td>
              <td>{nombrePlan(row)}</td>
              <td>{fechaTexto(row.fechaCreacion)}</td>
              <td>{fechaVigenciaTexto(row.validUntil) || '—'}</td>
              <td>{etiquetaEstado(row.estado)}</td>
              <td className="actions">
                {puedeFuncionalidad('validar-suscripciones:detalle') && (
                  <button type="button" className="ghost" onClick={() => void verDetalle(row, true)}>Ver detalle</button>
                )}
              </td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={8}>No hay suscripciones.</td></tr>}
        </tbody>
      </table>
      {detalle && (
        <section className="detalle-suscripcion" aria-labelledby="detalle-suscripcion-titulo">
          <h2 id="detalle-suscripcion-titulo">Detalle de la suscripción</h2>
          <section className="nuevo-pago-resumen" aria-label="Resumen de la suscripción">
            <div>
              <span>Liga</span>
              <strong>{dato(detalle.nombreLiga)}</strong>
            </div>
            <div>
              <span>Fecha de suscripción</span>
              <strong>{fechaTexto(detalle.fechaCreacion) || '—'}</strong>
            </div>
            <div>
              <span>Último plan</span>
              <strong>{nombrePlan(detalle)}</strong>
            </div>
            <div>
              <span>Fecha de último pago</span>
              <strong>{fechaTexto(fechaUltimoPago(detalle.pagos)) || '—'}</strong>
            </div>
            <div>
              <span>Fecha de vigencia</span>
              <strong>{fechaVigenciaTexto(detalle.validUntil) || '—'}</strong>
            </div>
            <div>
              <span>Estado</span>
              <strong className={claseEstado(detalle.estado)}>{etiquetaEstado(detalle.estado)}</strong>
            </div>
          </section>

          {detalle.motivoRechazo && (
            <p className="nuevo-pago-aviso rechazo">El recibo fue rechazado. Motivo: {detalle.motivoRechazo}</p>
          )}
          {detalle.montoDeclarado !== detalle.precio && (
            <p className="nuevo-pago-aviso">El monto declarado no coincide con el precio del plan. Revisa el recibo antes de validar.</p>
          )}

          <div className="detalle-suscripcion-columnas">
            <section className="nuevo-pago-panel">
              <h3>Titular</h3>
              <dl className="titular-linea">
                <div><dt>Cédula</dt><dd>{dato(detalle.cedula)}</dd></div>
                <div><dt>Nombre</dt><dd>{dato(detalle.nombres)}</dd></div>
                <div><dt>Usuario</dt><dd>{dato(detalle.nombreUsuario)}</dd></div>
                <div><dt>Teléfono</dt><dd>{dato(detalle.telefono)}</dd></div>
              </dl>
            </section>
          </div>

          <section className="nuevo-pago-panel">
            <h3>Pagos</h3>
            <div className="pagos-filtros">
              <label>
                Número de comprobante
                <input value={filtroComprobantePago} onChange={(event) => setFiltroComprobantePago(event.target.value)} />
              </label>
              <label>
                Fecha desde
                <FechaCampo
                  value={filtroFechaDesdePago || null}
                  onChange={(fecha) => setFiltroFechaDesdePago(fecha ?? '')}
                  ariaLabel="Fecha desde"
                />
              </label>
              <label>
                Estado
                <select value={filtroEstadoPago} onChange={(event) => setFiltroEstadoPago(event.target.value)}>
                  <option value="">Todos</option>
                  <option value="PENDIENTE">Pendiente</option>
                  <option value="VALIDADO">Validado</option>
                  <option value="RECHAZADO">Rechazado</option>
                </select>
              </label>
            </div>
            {puedeFuncionalidad('validar-suscripciones:registrar-pago') && (detalle.estado === 'ACTIVO' || detalle.estado === 'PENDIENTE') && (
              <div className="actions">
                <button type="button" disabled={ocupadoId === detalle.id} onClick={abrirRegistroPago}>
                  Registrar pago
                </button>
              </div>
            )}
            {detalle.pagos.length === 0 ? (
              <p>No hay pagos registrados.</p>
            ) : pagosVisibles.length === 0 ? (
              <p>No hay pagos con esos filtros.</p>
            ) : (
              <div className="nuevo-pago-historial">
                {pagosVisibles.map((pago) => {
                  const estado = estadoPago(pago)
                  const seleccionado = idPagoSeleccionado === pago.id
                  const pendienteValidacion = suscripcionRevisable && pagoPendienteRevision(pago)
                  return (
                    <article key={pago.id} className={seleccionado ? 'nuevo-pago-historial-item seleccionado' : 'nuevo-pago-historial-item'}>
                      <header>
                        <strong>{planes[pago.idPlanSuscripcion] || pago.periodoVigencia}</strong>
                        <span className={estado.clase}>{estado.texto}</span>
                      </header>
                      <dl>
                        <div><dt>Fecha</dt><dd>{fechaTexto(pago.fechaCreacion) || '—'}</dd></div>
                        <div><dt>Periodo</dt><dd>{etiquetaPeriodo(pago.periodoVigencia)}</dd></div>
                        <div><dt>Precio</dt><dd>{precioTexto(pago.precio)}</dd></div>
                        <div>
                          <dt>Comprobante</dt>
                          <dd className="comprobante-linea">
                            <span>{dato(pago.numeroComprobante)}</span>
                            {pago.reciboNombre && puedeFuncionalidad('validar-suscripciones:recibo') && (
                              <button type="button" className="icono-lupa" aria-label="Ver recibo" onClick={() => void verReciboPago(detalle, pago)}>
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
                          <div><dt>Motivo de rechazo</dt><dd>{pago.motivoRechazo}</dd></div>
                        )}
                      </dl>
                      {pendienteValidacion && (
                        <div className="pago-revision">
                          {puedeFuncionalidad('validar-suscripciones:validar') && (
                            <button type="button" disabled={ocupadoId === detalle.id} onClick={() => void validar(detalle, pago.id)}>
                              Validado
                            </button>
                          )}
                          {puedeFuncionalidad('validar-suscripciones:rechazar') && (
                            <button type="button" className="ghost" disabled={ocupadoId === detalle.id} onClick={() => abrirRechazo(pago.id)}>
                              Rechazar
                            </button>
                          )}
                        </div>
                      )}
                    </article>
                  )
                })}
              </div>
            )}
          </section>

          <div className="detalle-suscripcion-acciones">
            <div className="actions">
              {detalle.estado === 'ACTIVO' && detalle.reciboValidado && !detalle.vigenciaAmpliada && puedeFuncionalidad('validar-suscripciones:ampliar') && (
                <button type="button" disabled={ocupadoId === detalle.id} onClick={() => void ampliar(detalle)}>
                  Ampliar vigencia
                </button>
              )}
              {(detalle.estado === 'ACTIVO' || detalle.estado === 'PENDIENTE') && puedeFuncionalidad('validar-suscripciones:inactivar') && (
                <button type="button" className="ghost" disabled={ocupadoId === detalle.id} onClick={() => void inactivar(detalle)}>
                  Inactivar suscripción
                </button>
              )}
              {detalle.estado === 'INACTIVO' && puedeFuncionalidad('validar-suscripciones:activar') && (
                <button type="button" disabled={ocupadoId === detalle.id} onClick={() => void activar(detalle)}>
                  Activar
                </button>
              )}
              <button type="button" className="ghost" onClick={() => { setDetalle(null); setIdPagoSeleccionado(''); setFiltroComprobantePago(''); setFiltroFechaDesdePago(''); setFiltroEstadoPago(''); cerrarRechazo() }}>Cerrar</button>
            </div>
          </div>
        </section>
      )}
      {registrandoPago && detalle && (
        <div className="modal-fondo" role="presentation" onClick={cerrarRegistroPago}>
          <form
            className="modal registrar-pago"
            role="dialog"
            aria-modal="true"
            aria-labelledby="registrar-pago-titulo"
            onClick={(event) => event.stopPropagation()}
            onSubmit={(event) => void registrarPago(event)}
          >
            <h2 id="registrar-pago-titulo">Registrar pago</h2>
            <label>
              Método de pago
              <select value={metodoPago} onChange={(event) => setMetodoPago(event.target.value)}>
                <option value="EFECTIVO">Efectivo</option>
                <option value="TRANSFERENCIA">Transferencia</option>
              </select>
            </label>
            <fieldset className="nuevo-pago-paso">
              <legend>Plan</legend>
              {catalogoPlanes.length === 0 && <p>No hay planes activos.</p>}
              <div className="nuevo-pago-planes">
                {catalogoPlanes.map((plan) => (
                  <label key={plan.id} className={idPlanPago === plan.id ? 'nuevo-pago-plan elegido' : 'nuevo-pago-plan'}>
                    <input
                      type="radio"
                      name="plan-pago"
                      value={plan.id}
                      checked={idPlanPago === plan.id}
                      onChange={() => {
                        setIdPlanPago(plan.id)
                        setMontoPago(precioTexto(plan.precio))
                      }}
                    />
                    <span className="nuevo-pago-plan-nombre">{plan.nombre}</span>
                    <span className="nuevo-pago-plan-periodo">{etiquetaPeriodo(plan.periodoVigencia)}</span>
                    <strong>{precioTexto(plan.precio)}</strong>
                  </label>
                ))}
              </div>
            </fieldset>
            <label>
              Monto declarado
              <input value={montoPago} inputMode="decimal" onChange={(event) => setMontoPago(event.target.value)} />
            </label>
            {metodoPago === 'TRANSFERENCIA' && (
              <>
                <label>
                  Número de comprobante
                  <input value={comprobantePago} maxLength={80} onChange={(event) => setComprobantePago(event.target.value)} />
                </label>
                <label>
                  Recibo de la transferencia
                  <input type="file" accept="application/pdf,image/jpeg,image/png" onChange={(event) => setReciboPago(event.target.files?.[0] ?? null)} />
                </label>
              </>
            )}
            {errorPago && <p className="down">{errorPago}</p>}
            <div className="actions">
              {puedeFuncionalidad('validar-suscripciones:registrar-pago') && (
                <button type="submit" disabled={ocupadoId === detalle.id}>Guardar</button>
              )}
              <button type="button" className="ghost" onClick={cerrarRegistroPago}>Cancelar</button>
            </div>
          </form>
        </div>
      )}
      {rechazoPagoId && detalle && (
        <div className="modal-fondo" role="presentation" onClick={cerrarRechazo}>
          <form
            className="modal rechazo-recibo"
            role="dialog"
            aria-modal="true"
            aria-labelledby="rechazo-recibo-titulo"
            onClick={(event) => event.stopPropagation()}
            onSubmit={(event) => {
              event.preventDefault()
              void rechazar(detalle, rechazoPagoId)
            }}
          >
            <h2 id="rechazo-recibo-titulo">Rechazar</h2>
            <label>
              Motivo del rechazo
              <input
                value={motivoRechazo}
                onChange={(event) => {
                  setMotivoRechazo(event.target.value)
                  if (event.target.value.trim()) setErrorRechazo(null)
                }}
                maxLength={500}
                autoFocus
              />
            </label>
            {errorRechazo && <p className="down">{errorRechazo}</p>}
            <div className="actions">
              {puedeFuncionalidad('validar-suscripciones:rechazar') && (
                <button type="submit" disabled={ocupadoId === detalle.id}>Guardar</button>
              )}
              <button type="button" className="ghost" onClick={cerrarRechazo}>Cancelar</button>
            </div>
          </form>
        </div>
      )}
      {recibo && (
        <div className="modal-fondo" role="presentation" onClick={cerrarRecibo}>
          <div className="modal recibo-suscripcion" role="dialog" aria-modal="true" aria-labelledby="recibo-suscripcion-titulo" onClick={(event) => event.stopPropagation()}>
            <h2 id="recibo-suscripcion-titulo">Recibo</h2>
            <p className="resultado">{recibo.nombre}</p>
            {recibo.tipo.startsWith('image/') ? (
              <img src={recibo.url} alt={recibo.nombre} />
            ) : (
              <iframe title={recibo.nombre} src={recibo.url} />
            )}
            <button type="button" className="ghost" onClick={cerrarRecibo}>Cerrar</button>
          </div>
        </div>
      )}
    </section>
  )
}
