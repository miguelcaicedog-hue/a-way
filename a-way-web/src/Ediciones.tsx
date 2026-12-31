import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'
import { aDia, FechaCampo } from './Fecha'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'
import { canWrite, type Edition, type Profile, type ScopeChange } from './catalogoComun'
export function EditionScreen({ profile, leagueId, onScopeChange }: { profile: Profile; leagueId: string; onScopeChange: ScopeChange }) {
  const [rows, setRows] = useState<Edition[]>([])
  const [editing, setEditing] = useState<Edition | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [name, setName] = useState('')
  const [startsOn, setStartsOn] = useState('')
  const [endsOn, setEndsOn] = useState('')
  const [error, setError] = useState<string | null>(null)
  const writable = canWrite(profile)

  useEffect(() => {
    if (!leagueId) {
      setRows([])
      return
    }
    api<Edition[]>(`/api/editions?leagueId=${leagueId}`)
      .then(setRows)
      .catch((reason: Error) => setError(reason.message))
  }, [leagueId])

  function reset() {
    setEditing(null)
    setName('')
    setStartsOn('')
    setEndsOn('')
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const body = { leagueId, name, startsOn, endsOn }
    try {
      const saved = editing
        ? await api<Edition>(`/api/editions/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
        : await api<Edition>('/api/editions', { method: 'POST', body: JSON.stringify(body) })
      reset()
      setRows(await api<Edition[]>(`/api/editions?leagueId=${leagueId}`))
      onScopeChange({ editionId: saved.id })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar')
    }
  }

  async function remove(row: Edition) {
    setError(null)
    try {
      await api(`/api/editions/${row.id}`, { method: 'DELETE' })
      setRows(await api<Edition[]>(`/api/editions?leagueId=${leagueId}`))
      onScopeChange()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar')
    }
  }

  return (
    <section className="catalog">
      <table>
        <thead>
          <tr>
            <th>Nombre</th>
            <th>Inicio</th>
            <th>Fin</th>
            {writable && <th></th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td>{row.name}</td>
              <td>{aDia(row.startsOn)}</td>
              <td>{aDia(row.endsOn)}</td>
              {writable && (
                <td className="actions">
                  {puedeFuncionalidad('ediciones:editar') && <button type="button" onClick={() => { setEditing(row); setName(row.name); setStartsOn(row.startsOn); setEndsOn(row.endsOn) }}>Editar</button>}
                  {puedeFuncionalidad('ediciones:inactivar') && <button type="button" className="ghost" onClick={() => remove(row)}>Inactivar</button>}
                </td>
              )}
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={4}>No hay ediciones.</td></tr>}
        </tbody>
      </table>
      {writable && (editing ? puedeFuncionalidad('ediciones:editar') || puedeFuncionalidad('ediciones:guardar') : puedeFuncionalidad('ediciones:guardar')) && (
        <form ref={formEdicion} onSubmit={onSubmit}>
          <h2>{editing ? 'Editar edición' : 'Nueva edición'}</h2>
          <label>Nombre<input value={name} onChange={(event) => setName(event.target.value)} required /></label>
          <label>Inicio<FechaCampo value={startsOn || null} required onChange={(fecha) => setStartsOn(fecha ?? '')} /></label>
          <label>Fin<FechaCampo value={endsOn || null} required onChange={(fecha) => setEndsOn(fecha ?? '')} /></label>
          <div className="actions">
            {puedeFuncionalidad('ediciones:guardar') && <button type="submit">Guardar</button>}
            {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
          </div>
          {error && <p className="down">{error}</p>}
        </form>
      )}
    </section>
  )
}


