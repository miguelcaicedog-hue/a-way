import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'
import { puedeFuncionalidad } from './funcionalidades'

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

type Profile = {
  master: boolean
}

type Plan = {
  id: string
  nombre: string
}

type Suscripcion = {
  id: string
  idPlanSuscripcion: string
  nombres: string
  cedula: string
  correo: string
  nombreLiga: string
  nombreUsuario: string
  periodoVigencia: string
  precio: number
  metodoPago: string
  reciboNombre: string
  reciboValidado: boolean
  vigenciaAmpliada: boolean
  estado: string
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
  if (estado === 'INACTIVO') return 'Inactivo'
  if (estado === 'ELIMINADO') return 'Eliminado'
  return estado ? 'Activo' : ''
}

function normalizar(row: Record<string, unknown>): Suscripcion {
  return {
    id: texto(row.id),
    nombres: texto(row.nombres ?? row.displayName),
    cedula: texto(row.cedula),
    correo: texto(row.correo ?? row.email),
    nombreLiga: texto(row.nombreLiga ?? row.liga),
    idPlanSuscripcion: texto(row.idPlanSuscripcion),
    nombreUsuario: texto(row.nombreUsuario ?? row.username),
    periodoVigencia: texto(row.periodoVigencia),
    precio: Number(row.precio ?? 0),
    metodoPago: texto(row.metodoPago) || 'TRANSFERENCIA',
    reciboNombre: texto(row.reciboNombre),
    reciboValidado: bandera(row.reciboValidado),
    vigenciaAmpliada: bandera(row.vigenciaAmpliada),
    estado: texto(row.estado) || 'ACTIVO',
  }
}

export function ValidarSuscripcionesScreen({ profile }: { profile: Profile }) {
  const [rows, setRows] = useState<Suscripcion[]>([])
  const [planes, setPlanes] = useState<Record<string, string>>({})
  const [filtroLiga, setFiltroLiga] = useState('')
  const [filtroCedula, setFiltroCedula] = useState('')
  const [filtroCorreo, setFiltroCorreo] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('PENDIENTE')
  const [error, setError] = useState<string | null>(null)
  const [ocupadoId, setOcupadoId] = useState<string | null>(null)

  function url(liga: string, cedula: string, correo: string, estado: string) {
    const params = new URLSearchParams()
    if (liga.trim()) params.set('nombreLiga', liga.trim())
    if (cedula.trim()) params.set('cedula', cedula.trim())
    if (correo.trim()) params.set('correo', correo.trim())
    params.set('estado', estado || 'PENDIENTE')
    return `/api/suscripciones?${params.toString()}`
  }

  function cargar(liga = filtroLiga, cedula = filtroCedula, correo = filtroCorreo, estado = filtroEstado) {
    return Promise.all([
      api<unknown>(url(liga, cedula, correo, estado)),
      api<Plan[]>('/api/planes-suscripcion').catch(() => [] as Plan[]),
    ]).then(([body, catalogo]) => {
      const lista = Array.isArray(body) ? body : []
      setRows(lista.map((item) => normalizar((item ?? {}) as Record<string, unknown>)))
      const nombres: Record<string, string> = {}
      for (const plan of catalogo) {
        nombres[plan.id] = plan.nombre
      }
      setPlanes(nombres)
    })
  }

  useEffect(() => {
    if (!profile.master) {
      setRows([])
      return
    }
    cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado).catch((reason: Error) => setError(reason.message))
  }, [profile.master])

  function consultar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado).catch((reason: Error) => setError(reason.message))
  }

  async function verRecibo(row: Suscripcion) {
    setError(null)
    try {
      const response = await fetch(`${apiBase}/api/suscripciones/${row.id}/recibo`, { credentials: 'include' })
      if (!response.ok) {
        const body = await response.json().catch(() => ({ error: 'No se pudo abrir el recibo' }))
        throw new Error(typeof body.error === 'string' ? body.error : 'No se pudo abrir el recibo')
      }
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      window.open(url, '_blank', 'noopener,noreferrer')
      window.setTimeout(() => URL.revokeObjectURL(url), 60_000)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo abrir el recibo')
    }
  }

  async function validar(row: Suscripcion) {
    setError(null)
    setOcupadoId(row.id)
    try {
      await api(`/api/suscripciones/${row.id}/validar`, { method: 'POST' })
      await cargar(filtroLiga, filtroCedula, filtroCorreo, filtroEstado)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo validar el recibo')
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
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo activar la suscripción')
    } finally {
      setOcupadoId(null)
    }
  }

  if (!profile.master) {
    return <p>Solo el master valida las suscripciones.</p>
  }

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
            <th>Usuario</th>
            <th>Nombres</th>
            <th>Cédula</th>
            <th>Correo</th>
            <th>Plan</th>
            <th>Periodo</th>
            <th>Precio</th>
            <th>Pago</th>
            <th>Recibo</th>
            <th>Vigencia</th>
            <th>Estado</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>{row.nombreLiga}</td>
              <td>{row.nombreUsuario}</td>
              <td>{row.nombres}</td>
              <td>{row.cedula}</td>
              <td>{row.correo}</td>
              <td>{planes[row.idPlanSuscripcion] || row.periodoVigencia}</td>
              <td>{etiquetaPeriodo(row.periodoVigencia)}</td>
              <td>{precioTexto(row.precio)}</td>
              <td>{row.metodoPago}</td>
              <td>{row.reciboValidado ? 'Validado' : 'Pendiente'}</td>
              <td>{row.vigenciaAmpliada ? 'Ampliada' : 'Prueba'}</td>
              <td>{etiquetaEstado(row.estado)}</td>
              <td className="actions">
                <button type="button" className="ghost" onClick={() => void verRecibo(row)}>Ver recibo</button>
                {row.estado === 'ACTIVO' && !row.reciboValidado && puedeFuncionalidad('validar-suscripciones:validar') && (
                  <button type="button" disabled={ocupadoId === row.id} onClick={() => void validar(row)}>
                    Validar recibo
                  </button>
                )}
                {row.estado === 'ACTIVO' && row.reciboValidado && !row.vigenciaAmpliada && puedeFuncionalidad('validar-suscripciones:ampliar') && (
                  <button type="button" disabled={ocupadoId === row.id} onClick={() => void ampliar(row)}>
                    Ampliar vigencia
                  </button>
                )}
                {row.estado === 'ACTIVO' && puedeFuncionalidad('validar-suscripciones:inactivar') && (
                  <button type="button" className="ghost" disabled={ocupadoId === row.id} onClick={() => void inactivar(row)}>
                    Inactivar
                  </button>
                )}
                {row.estado === 'INACTIVO' && puedeFuncionalidad('validar-suscripciones:activar') && (
                  <button type="button" disabled={ocupadoId === row.id} onClick={() => void activar(row)}>
                    Activar
                  </button>
                )}
              </td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={13}>No hay suscripciones.</td></tr>}
        </tbody>
      </table>
    </section>
  )
}
