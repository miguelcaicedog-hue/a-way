import { useEffect, useState } from 'react'
import { api } from './api'
import { aDia } from './Fecha'
import { puedeFuncionalidad } from './funcionalidades'

type Category = { id: string; name: string }

type Grupo = { id: string; nombre: string }

type Equipo = {
  teamId: string
  equipo: string
  groupId: string | null
  grupo: string
  puntos: number
  goles: number
}

type Panel = { grupos: Grupo[]; equipos: Equipo[] }

type Sancion = {
  id: string
  tipo: string
  etiqueta: string
  puntos: number
  goles: number
  motivo: string
  fecha: string
}

type Detalle = {
  teamId: string
  equipo: string
  grupo: string
  sanciones: Sancion[]
}

const TIPOS = [
  { id: 'PUNTOS', etiqueta: 'Reducción de puntos' },
  { id: 'GOLES', etiqueta: 'Reducción de goles' },
  { id: 'AMBOS', etiqueta: 'Reducción de puntos y goles' },
]

function cantidades(item: Sancion) {
  const partes = []
  if (item.puntos > 0) partes.push(`${item.puntos} ${item.puntos === 1 ? 'punto' : 'puntos'}`)
  if (item.goles > 0) partes.push(`${item.goles} ${item.goles === 1 ? 'gol' : 'goles'}`)
  return partes.join(' · ')
}

export function SancionesEquipoScreen({ editionId }: { editionId: string }) {
  const [categories, setCategories] = useState<Category[]>([])
  const [categoryId, setCategoryId] = useState('')
  const [groupId, setGroupId] = useState('')
  const [nombre, setNombre] = useState('')
  const [panel, setPanel] = useState<Panel | null>(null)
  const [teamId, setTeamId] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    setCategories([])
    setCategoryId('')
    setGroupId('')
    setNombre('')
    setPanel(null)
    setTeamId(null)
  }, [editionId])

  useEffect(() => {
    if (!editionId) return
    api<Category[]>(`/api/categories?editionId=${editionId}&estado=ACTIVO`)
      .then((items) => {
        setCategories(items)
        setCategoryId((actual) => actual || items[0]?.id || '')
      })
      .catch((reason: Error) => setError(reason.message))
  }, [editionId])

  useEffect(() => {
    if (!editionId || !categoryId) {
      setPanel(null)
      return
    }
    const params = new URLSearchParams({ editionId, categoryId })
    if (groupId) params.set('groupId', groupId)
    if (nombre.trim()) params.set('nombre', nombre.trim())
    const espera = window.setTimeout(() => {
      api<Panel>(`/api/sanciones-equipo?${params.toString()}`)
        .then((respuesta) => {
          setPanel(respuesta)
          setError(null)
        })
        .catch((reason: Error) => setError(reason.message))
    }, 250)
    return () => window.clearTimeout(espera)
  }, [editionId, categoryId, groupId, nombre, teamId])

  return (
    <section className="catalog">
      {error && <p className="down">{error}</p>}
      {!editionId && <p>Selecciona una edición.</p>}
      {editionId && (
        <form className="filtros" onSubmit={(event) => event.preventDefault()}>
          <label>
            Categoría
            <select
              value={categoryId}
              onChange={(event) => {
                setCategoryId(event.target.value)
                setGroupId('')
              }}
            >
              {categories.map((item) => (
                <option key={item.id} value={item.id}>{item.name}</option>
              ))}
            </select>
          </label>
          <label>
            Grupo
            <select value={groupId} onChange={(event) => setGroupId(event.target.value)}>
              <option value="">Todos</option>
              {(panel?.grupos ?? []).map((item) => (
                <option key={item.id} value={item.id}>{item.nombre}</option>
              ))}
            </select>
          </label>
          <label>
            Equipo
            <input value={nombre} onChange={(event) => setNombre(event.target.value)} />
          </label>
        </form>
      )}
      <table>
        <thead>
          <tr>
            <th>Equipo</th>
            <th>Grupo</th>
            <th>Puntos reducidos</th>
            <th>Goles reducidos</th>
          </tr>
        </thead>
        <tbody>
          {(panel?.equipos ?? []).map((equipo) => (
            <tr key={equipo.teamId} className="fila-jugador" onClick={() => setTeamId(equipo.teamId)}>
              <td>{equipo.equipo}</td>
              <td>{equipo.grupo}</td>
              <td>{equipo.puntos}</td>
              <td>{equipo.goles}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {panel && panel.equipos.length === 0 && <p>No hay equipos con ese filtro.</p>}
      {teamId && categoryId && (
        <SancionModal
          teamId={teamId}
          categoryId={categoryId}
          onClose={() => setTeamId(null)}
        />
      )}
    </section>
  )
}

function SancionModal({
  teamId,
  categoryId,
  onClose,
}: {
  teamId: string
  categoryId: string
  onClose: () => void
}) {
  const [detalle, setDetalle] = useState<Detalle | null>(null)
  const [tipo, setTipo] = useState('PUNTOS')
  const [puntos, setPuntos] = useState('1')
  const [goles, setGoles] = useState('1')
  const [motivo, setMotivo] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState(false)

  function cargar() {
    return api<Detalle>(`/api/sanciones-equipo/equipo?categoryId=${categoryId}&teamId=${teamId}`).then(setDetalle)
  }

  useEffect(() => {
    cargar().catch((reason: Error) => setError(reason.message))
  }, [teamId, categoryId])

  const pidePuntos = tipo === 'PUNTOS' || tipo === 'AMBOS'
  const pideGoles = tipo === 'GOLES' || tipo === 'AMBOS'

  async function agregar() {
    const cantidadPuntos = Number(puntos)
    const cantidadGoles = Number(goles)
    if (pidePuntos && (!Number.isInteger(cantidadPuntos) || cantidadPuntos < 1)) {
      setError('Indica los puntos a reducir')
      return
    }
    if (pideGoles && (!Number.isInteger(cantidadGoles) || cantidadGoles < 1)) {
      setError('Indica los goles a reducir')
      return
    }
    if (!motivo.trim()) {
      setError('Indica el motivo')
      return
    }
    setOcupado(true)
    setError(null)
    try {
      const respuesta = await api<Detalle>('/api/sanciones-equipo', {
        method: 'POST',
        body: JSON.stringify({
          categoryId,
          teamId,
          tipo,
          puntos: pidePuntos ? cantidadPuntos : 0,
          goles: pideGoles ? cantidadGoles : 0,
          motivo: motivo.trim(),
        }),
      })
      setMotivo('')
      setDetalle(respuesta)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'No se pudo agregar la sanción')
    } finally {
      setOcupado(false)
    }
  }

  async function quitar(id: string) {
    setOcupado(true)
    setError(null)
    try {
      await api(`/api/sanciones-equipo/${id}`, { method: 'DELETE' })
      await cargar()
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'No se pudo quitar la sanción')
    } finally {
      setOcupado(false)
    }
  }

  return (
    <div className="modal-fondo" role="presentation">
      <section className="modal partido" role="dialog" aria-modal="true" aria-label="Sanciones del equipo">
        <div className="partido-cabecera">
          <h2>{detalle ? `${detalle.equipo} · ${detalle.grupo}` : 'Equipo'}</h2>
          <button type="button" className="ghost" onClick={onClose}>Cerrar</button>
        </div>
        {error && <p className="down">{error}</p>}
        <form className="filtros" onSubmit={(event) => event.preventDefault()}>
          <label>
            Tipo
            <select value={tipo} onChange={(event) => setTipo(event.target.value)}>
              {TIPOS.map((item) => (
                <option key={item.id} value={item.id}>{item.etiqueta}</option>
              ))}
            </select>
          </label>
          {pidePuntos && (
            <label>
              Puntos
              <input type="number" min={1} value={puntos} onChange={(event) => setPuntos(event.target.value)} required />
            </label>
          )}
          {pideGoles && (
            <label>
              Goles
              <input type="number" min={1} value={goles} onChange={(event) => setGoles(event.target.value)} required />
            </label>
          )}
          <label className="motivo-suspension">
            Motivo
            <input value={motivo} maxLength={200} onChange={(event) => setMotivo(event.target.value)} />
          </label>
          {puedeFuncionalidad('sanciones-equipo:agregar') && (
            <button type="button" disabled={ocupado} onClick={agregar}>Agregar</button>
          )}
        </form>
        <ul className="lista-detalle">
          {(detalle?.sanciones ?? []).map((item) => (
            <li key={item.id}>
              <span>{aDia(item.fecha)}</span>
              <span>{item.etiqueta}</span>
              <span>{cantidades(item)}</span>
              <span>{item.motivo}</span>
              {puedeFuncionalidad('sanciones-equipo:quitar') && (
                <button type="button" className="ghost" disabled={ocupado} onClick={() => quitar(item.id)}>Quitar</button>
              )}
            </li>
          ))}
          {(detalle?.sanciones.length ?? 0) === 0 && <li className="vacio">No tiene sanciones.</li>}
        </ul>
      </section>
    </div>
  )
}
