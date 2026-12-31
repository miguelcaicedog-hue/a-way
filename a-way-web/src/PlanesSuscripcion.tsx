import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'

type Profile = {
  master: boolean
}

type Plan = {
  id: string
  nombre: string
  periodoVigencia: string
  precio: number
  orden: number
  estado: string
}

const PERIODOS = [
  { id: 'MENSUAL', label: 'Mensual' },
  { id: 'TRIMESTRAL', label: 'Trimestral' },
  { id: 'SEMESTRAL', label: 'Semestral' },
  { id: 'ANUAL', label: 'Anual' },
]

function etiquetaEstado(estado: string) {
  return estado === 'INACTIVO' ? 'Inactivo' : 'Activo'
}

function etiquetaPeriodo(periodo: string) {
  return PERIODOS.find((item) => item.id === periodo)?.label ?? periodo
}

function precioTexto(valor: number) {
  return Number(valor ?? 0).toFixed(2)
}

export function PlanesSuscripcionScreen({ profile }: { profile: Profile }) {
  const [rows, setRows] = useState<Plan[]>([])
  const [filtroNombre, setFiltroNombre] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVO')
  const [nombre, setNombre] = useState('')
  const [periodoVigencia, setPeriodoVigencia] = useState('MENSUAL')
  const [precio, setPrecio] = useState('0.00')
  const [orden, setOrden] = useState('1')
  const [estado, setEstado] = useState('ACTIVO')
  const [editing, setEditing] = useState<Plan | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [error, setError] = useState<string | null>(null)

  function url(texto: string, estadoFiltro: string) {
    const params = new URLSearchParams()
    if (texto.trim()) params.set('nombre', texto.trim())
    if (estadoFiltro) params.set('estado', estadoFiltro)
    const query = params.toString()
    return query ? `/api/planes-suscripcion?${query}` : '/api/planes-suscripcion'
  }

  function cargar(texto: string, estadoFiltro: string) {
    return api<Plan[]>(url(texto, estadoFiltro)).then((lista) => {
      setRows([...lista].sort((a, b) => a.orden - b.orden || a.nombre.localeCompare(b.nombre)))
    })
  }

  useEffect(() => {
    if (!profile.master) {
      setRows([])
      return
    }
    cargar(filtroNombre, filtroEstado).catch((reason: Error) => setError(reason.message))
  }, [profile.master])

  function consultar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    cargar(filtroNombre, filtroEstado).catch((reason: Error) => setError(reason.message))
  }

  function reset() {
    setEditing(null)
    setNombre('')
    setPeriodoVigencia('MENSUAL')
    setPrecio('0.00')
    setOrden('1')
    setEstado('ACTIVO')
  }

  function editar(row: Plan) {
    setEditing(row)
    setNombre(row.nombre)
    setPeriodoVigencia(row.periodoVigencia)
    setPrecio(precioTexto(row.precio))
    setOrden(String(row.orden ?? 1))
    setEstado(row.estado === 'INACTIVO' ? 'INACTIVO' : 'ACTIVO')
  }

  async function guardar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const ordenNumero = Number(orden)
    if (!Number.isInteger(ordenNumero) || ordenNumero < 1) {
      setError('El orden debe ser un entero positivo')
      return
    }
    const body = {
      nombre: nombre.trim(),
      periodoVigencia,
      precio: Number(precio),
      orden: ordenNumero,
      estado,
    }
    try {
      if (editing) {
        await api(`/api/planes-suscripcion/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
      } else {
        await api('/api/planes-suscripcion', { method: 'POST', body: JSON.stringify(body) })
      }
      reset()
      await cargar(filtroNombre, filtroEstado)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar el plan')
    }
  }

  async function inactivar(row: Plan) {
    setError(null)
    try {
      await api(`/api/planes-suscripcion/${row.id}`, { method: 'DELETE' })
      if (editing?.id === row.id) reset()
      await cargar(filtroNombre, filtroEstado)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar el plan')
    }
  }

  if (!profile.master) {
    return <p>Solo el master administra los planes.</p>
  }

  return (
    <section className="catalog">
      <form className="filtros" onSubmit={consultar}>
        <label>
          Nombre
          <input value={filtroNombre} onChange={(event) => setFiltroNombre(event.target.value)} />
        </label>
        <label>
          Estado
          <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
            <option value="ACTIVO">Activo</option>
            <option value="INACTIVO">Inactivo</option>
            <option value="">Todos</option>
          </select>
        </label>
        <button type="submit">Consultar</button>
      </form>
      {error && <p className="down">{error}</p>}
      <table>
        <thead>
          <tr>
            <th>Orden</th>
            <th>Nombre</th>
            <th>Periodo de vigencia</th>
            <th>Precio</th>
            <th>Estado</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>{row.orden}</td>
              <td>{row.nombre}</td>
              <td>{etiquetaPeriodo(row.periodoVigencia)}</td>
              <td>{precioTexto(row.precio)}</td>
              <td>{etiquetaEstado(row.estado)}</td>
              <td className="actions">
                {puedeFuncionalidad('planes-suscripcion:editar') && (
                  <button type="button" onClick={() => editar(row)}>Editar</button>
                )}
                {row.estado === 'ACTIVO' && puedeFuncionalidad('planes-suscripcion:inactivar') && (
                  <button type="button" className="ghost" onClick={() => void inactivar(row)}>Inactivar</button>
                )}
              </td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={6}>No hay planes.</td></tr>}
        </tbody>
      </table>
      {(editing ? puedeFuncionalidad('planes-suscripcion:editar') || puedeFuncionalidad('planes-suscripcion:guardar') : puedeFuncionalidad('planes-suscripcion:guardar')) && (
        <form ref={formEdicion} onSubmit={guardar}>
          <h2>{editing ? 'Editar plan' : 'Nuevo plan'}</h2>
          <label>
            Nombre
            <input value={nombre} maxLength={80} required onChange={(event) => setNombre(event.target.value)} />
          </label>
          <label>
            Periodo de vigencia
            <select value={periodoVigencia} onChange={(event) => setPeriodoVigencia(event.target.value)}>
              {PERIODOS.map((item) => (
                <option key={item.id} value={item.id}>{item.label}</option>
              ))}
            </select>
          </label>
          <label>
            Precio
            <input type="number" min={0} step="0.01" required value={precio} onChange={(event) => setPrecio(event.target.value)} />
          </label>
          <label>
            Orden
            <input type="number" min={1} step={1} required value={orden} onChange={(event) => setOrden(event.target.value)} />
          </label>
          <label>
            Estado
            <select value={estado} onChange={(event) => setEstado(event.target.value)}>
              <option value="ACTIVO">Activo</option>
              <option value="INACTIVO">Inactivo</option>
            </select>
          </label>
          <div className="actions">
            {puedeFuncionalidad('planes-suscripcion:guardar') && <button type="submit">Guardar</button>}
            {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
          </div>
        </form>
      )}
    </section>
  )
}
