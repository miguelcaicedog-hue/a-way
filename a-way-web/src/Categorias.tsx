import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'
import { canWrite, type Category, type Profile } from './catalogoComun'
export function CategoryScreen({ profile, editionId }: { profile: Profile; editionId: string }) {
  const [rows, setRows] = useState<Category[]>([])
  const [editing, setEditing] = useState<Category | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [name, setName] = useState('')
  const [maxPlayers, setMaxPlayers] = useState('25')
  const [cantidadGrupos, setCantidadGrupos] = useState('1')
  const [equiposPorGrupo, setEquiposPorGrupo] = useState('')
  const [cantidadFases, setCantidadFases] = useState('1')
  const [valorPagoPartido, setValorPagoPartido] = useState('0.00')
  const [valorCobroEquipo, setValorCobroEquipo] = useState('0.00')
  const [valorPagoSinPito, setValorPagoSinPito] = useState('0.00')
  const [estado, setEstado] = useState('ACTIVO')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVO')
  const [error, setError] = useState<string | null>(null)
  const writable = canWrite(profile)

  useEffect(() => {
    if (!editionId) {
      setRows([])
      return
    }
    setFiltroEstado('ACTIVO')
    api<Category[]>(`/api/categories?editionId=${editionId}&estado=ACTIVO`)
      .then(setRows)
      .catch((reason: Error) => setError(reason.message))
  }, [editionId])

  function reset() {
    setEditing(null)
    setName('')
    setMaxPlayers('25')
    setCantidadGrupos('1')
    setEquiposPorGrupo('')
    setCantidadFases('1')
    setValorPagoPartido('0.00')
    setValorCobroEquipo('0.00')
    setValorPagoSinPito('0.00')
    setEstado('ACTIVO')
  }

  async function reload(estadoFiltro = filtroEstado) {
    const params = new URLSearchParams({ editionId })
    if (estadoFiltro) params.set('estado', estadoFiltro)
    else params.set('estado', 'TODOS')
    setRows(await api<Category[]>(`/api/categories?${params.toString()}`))
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const equipos = equiposPorGrupo.trim()
    const body = {
      editionId,
      name,
      maxPlayers: Number(maxPlayers),
      cantidadGrupos: Number(cantidadGrupos),
      equiposPorGrupo: equipos === '' ? null : Number(equipos),
      cantidadFases: Number(cantidadFases),
      valorPagoPartido: Number(valorPagoPartido),
      valorCobroEquipo: Number(valorCobroEquipo),
      valorPagoSinPito: Number(valorPagoSinPito),
      estado,
    }
    try {
      if (editing) {
        await api(`/api/categories/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
      } else {
        await api('/api/categories', { method: 'POST', body: JSON.stringify(body) })
      }
      reset()
      await reload()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar')
    }
  }

  async function remove(row: Category) {
    setError(null)
    try {
      await api(`/api/categories/${row.id}`, { method: 'DELETE' })
      await reload()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar')
    }
  }

  return (
    <section className="catalog">
      {!editionId && <p>Selecciona una edición.</p>}
      {editionId && (
        <form className="filtros" onSubmit={(event) => event.preventDefault()}>
          <label>
            Estado
            <select value={filtroEstado} onChange={(event) => { setFiltroEstado(event.target.value); reload(event.target.value).catch((reason: Error) => setError(reason.message)) }}>
              <option value="ACTIVO">Activa</option>
              <option value="INACTIVO">Inactiva</option>
              <option value="">Todos</option>
            </select>
          </label>
        </form>
      )}
      <table>
        <thead>
          <tr>
            <th>Nombre</th>
            <th>Jugadores</th>
            <th>Grupos</th>
            <th>Equipos por grupo</th>
            <th>Fases</th>
            <th>Estado</th>
            {writable && <th></th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>{row.name}</td>
              <td>{row.maxPlayers}</td>
              <td>{row.cantidadGrupos}</td>
              <td>{row.equiposPorGrupo ?? 'Todos'}</td>
              <td>{row.cantidadFases}</td>
              <td>{row.estado === 'INACTIVO' ? 'Inactiva' : 'Activa'}</td>
              {writable && (
                <td className="actions">
                  {puedeFuncionalidad('categorias:editar') && <button type="button" onClick={() => { setEditing(row); setName(row.name); setMaxPlayers(String(row.maxPlayers)); setCantidadGrupos(String(row.cantidadGrupos)); setEquiposPorGrupo(row.equiposPorGrupo == null ? '' : String(row.equiposPorGrupo)); setCantidadFases(String(row.cantidadFases)); setValorPagoPartido(Number(row.valorPagoPartido ?? 0).toFixed(2)); setValorCobroEquipo(Number(row.valorCobroEquipo ?? 0).toFixed(2)); setValorPagoSinPito(Number(row.valorPagoSinPito ?? 0).toFixed(2)); setEstado(row.estado === 'INACTIVO' ? 'INACTIVO' : 'ACTIVO') }}>Editar</button>}
                  {row.estado !== 'INACTIVO' && puedeFuncionalidad('categorias:inactivar') && <button type="button" className="ghost" onClick={() => remove(row)}>Inactivar</button>}
                </td>
              )}
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={writable ? 7 : 6}>No hay categorías.</td></tr>}
        </tbody>
      </table>
      {writable && editionId && (editing ? puedeFuncionalidad('categorias:editar') || puedeFuncionalidad('categorias:guardar') : puedeFuncionalidad('categorias:guardar')) && (
        <form ref={formEdicion} onSubmit={onSubmit}>
          <h2>{editing ? 'Editar categoría' : 'Nueva categoría'}</h2>
          <label>Nombre<input value={name} onChange={(event) => setName(event.target.value)} required /></label>
          <label>Máximo de jugadores<input type="number" min={1} value={maxPlayers} onChange={(event) => setMaxPlayers(event.target.value)} required /></label>
          <label>Grupos<input type="number" min={1} value={cantidadGrupos} onChange={(event) => setCantidadGrupos(event.target.value)} required /></label>
          <label>Equipos por grupo<input type="number" min={1} value={equiposPorGrupo} onChange={(event) => setEquiposPorGrupo(event.target.value)} placeholder="Todos" /></label>
          <label>Fases<input type="number" min={1} value={cantidadFases} onChange={(event) => setCantidadFases(event.target.value)} required /></label>
          <fieldset className="grupo-arbitraje">
            <legend>Arbitraje</legend>
            <label>
              Valor cobro equipo
              <input type="number" min={0} step="0.01" required value={valorCobroEquipo} onChange={(event) => setValorCobroEquipo(event.target.value)} />
            </label>
            <label>
              Valor a pagar arbitraje
              <input type="number" min={0} step="0.01" required value={valorPagoPartido} onChange={(event) => setValorPagoPartido(event.target.value)} />
            </label>
            <label>
              Valor a pagar si árbitro no pita
              <input type="number" min={0} step="0.01" required value={valorPagoSinPito} onChange={(event) => setValorPagoSinPito(event.target.value)} />
            </label>
          </fieldset>
          <label>
            Estado
            <select value={estado} onChange={(event) => setEstado(event.target.value)}>
              <option value="ACTIVO">Activa</option>
              <option value="INACTIVO">Inactiva</option>
            </select>
          </label>
          <div className="actions">
            {puedeFuncionalidad('categorias:guardar') && <button type="submit">Guardar</button>}
            {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
          </div>
          {error && <p className="down">{error}</p>}
        </form>
      )}
    </section>
  )
}


