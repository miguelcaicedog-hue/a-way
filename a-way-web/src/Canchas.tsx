import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'

type Profile = {
  master: boolean
  memberships: { role: string }[]
}

type Cancha = {
  id: string
  leagueId: string
  descripcion: string
  alias: string | null
  estado: string
}

function canWrite(profile: Profile) {
  return profile.master || profile.memberships.some((item) => item.role === 'ADMINISTRATIVO' || item.role === 'ASISTENTE')
}

function etiqueta(estado: string) {
  return estado === 'INACTIVO' ? 'Inactivo' : 'Activo'
}

export function CanchasScreen({ profile, leagueId }: { profile: Profile; leagueId: string }) {
  const [rows, setRows] = useState<Cancha[]>([])
  const [filtroDescripcion, setFiltroDescripcion] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVO')
  const [descripcion, setDescripcion] = useState('')
  const [alias, setAlias] = useState('')
  const [estado, setEstado] = useState('ACTIVO')
  const [editing, setEditing] = useState<Cancha | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [error, setError] = useState<string | null>(null)
  const writable = canWrite(profile)

  function url(texto: string, estadoFiltro: string) {
    const params = new URLSearchParams({ leagueId })
    if (texto.trim()) params.set('descripcion', texto.trim())
    if (estadoFiltro) params.set('estado', estadoFiltro)
    return `/api/canchas?${params.toString()}`
  }

  function cargar(texto: string, estadoFiltro: string) {
    return api<Cancha[]>(url(texto, estadoFiltro)).then(setRows)
  }

  useEffect(() => {
    if (!leagueId) {
      setRows([])
      return
    }
    cargar(filtroDescripcion, filtroEstado).catch((reason: Error) => setError(reason.message))
  }, [leagueId])

  function consultar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    cargar(filtroDescripcion, filtroEstado).catch((reason: Error) => setError(reason.message))
  }

  function reset() {
    setEditing(null)
    setDescripcion('')
    setAlias('')
    setEstado('ACTIVO')
  }

  function editar(row: Cancha) {
    setEditing(row)
    setDescripcion(row.descripcion)
    setAlias(row.alias ?? '')
    setEstado(row.estado)
  }

  async function guardar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const body = {
      leagueId,
      descripcion: descripcion.trim(),
      alias: alias.trim() || null,
      estado,
    }
    try {
      if (editing) {
        await api(`/api/canchas/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
      } else {
        await api('/api/canchas', { method: 'POST', body: JSON.stringify(body) })
      }
      reset()
      await cargar(filtroDescripcion, filtroEstado)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar la cancha')
    }
  }

  async function eliminar(row: Cancha) {
    setError(null)
    try {
      await api(`/api/canchas/${row.id}`, { method: 'DELETE' })
      if (editing?.id === row.id) reset()
      await cargar(filtroDescripcion, filtroEstado)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar la cancha')
    }
  }

  return (
    <section className="catalog">
      {!leagueId && <p>Selecciona una liga.</p>}
      {leagueId && (
        <form className="filtros" onSubmit={consultar}>
          <label>
            Descripción
            <input value={filtroDescripcion} onChange={(event) => setFiltroDescripcion(event.target.value)} />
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
      )}
      <table>
        <thead>
          <tr>
            <th>Descripción</th>
            <th>Alias</th>
            <th>Estado</th>
            {writable && <th></th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>{row.descripcion}</td>
              <td>{row.alias ?? ''}</td>
              <td>{etiqueta(row.estado)}</td>
              {writable && (
                <td className="actions">
                  {puedeFuncionalidad('canchas:editar') && <button type="button" onClick={() => editar(row)}>Editar</button>}
                  {puedeFuncionalidad('canchas:inactivar') && <button type="button" className="ghost" onClick={() => eliminar(row)}>Inactivar</button>}
                </td>
              )}
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={writable ? 4 : 3}>No hay canchas.</td></tr>}
        </tbody>
      </table>
      {writable && leagueId && (editing ? puedeFuncionalidad('canchas:editar') || puedeFuncionalidad('canchas:guardar') : puedeFuncionalidad('canchas:guardar')) && (
        <form ref={formEdicion} onSubmit={guardar}>
          <h2>{editing ? 'Editar cancha' : 'Nueva cancha'}</h2>
          <label>
            Descripción
            <input value={descripcion} maxLength={160} required onChange={(event) => setDescripcion(event.target.value)} />
          </label>
          <label>
            Alias
            <input value={alias} maxLength={80} onChange={(event) => setAlias(event.target.value)} />
          </label>
          <label>
            Estado
            <select value={estado} onChange={(event) => setEstado(event.target.value)}>
              <option value="ACTIVO">Activo</option>
              <option value="INACTIVO">Inactivo</option>
            </select>
          </label>
          <div className="actions">
            {puedeFuncionalidad('canchas:guardar') && <button type="submit">Guardar</button>}
            {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
          </div>
          {error && <p className="down">{error}</p>}
        </form>
      )}
    </section>
  )
}
