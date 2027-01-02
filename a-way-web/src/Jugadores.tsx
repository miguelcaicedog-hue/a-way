import { useEffect, useRef, useState, type ChangeEvent, type FormEvent, type MouseEvent } from 'react'
import { api, encabezadoLiga, fetchAutorizado } from './api'
import { IconoPdf } from './DescargarImagen'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'
import { canWrite, type Category, type Profile, type Team } from './catalogoComun'
type TeamEntry = {
  id: string
  teamId: string
  teamName: string
  categoryId: string
  categoryName: string
  leagueId: string
}

function aliasFromName(fullName: string) {
  const parts = fullName.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 2) {
    return parts.join(' ')
  }
  if (parts.length < 4) {
    return ''
  }
  return `${parts[0]} ${parts[2]}`
}

type Player = {
  id: string
  teamEntryId: string
  teamId: string
  teamName: string
  categoryId: string
  name: string
  alias: string | null
  cedula: string
  numeroCamisa: number
  rotationDegrees: number
  estado: string
  habilitado: boolean
  reemplazo: boolean
  hasPhoto: boolean
}

export function PlayerScreen({ profile, leagueId, editionId, equipoInicial = null }: { profile: Profile; leagueId: string; editionId: string; equipoInicial?: { categoryId: string; teamId: string } | null }) {
  const [categories, setCategories] = useState<Category[]>([])
  const [categoryId, setCategoryId] = useState('')
  const [teams, setTeams] = useState<Team[]>([])
  const [teamId, setTeamId] = useState('')
  const [entry, setEntry] = useState<TeamEntry | null>(null)
  const [rows, setRows] = useState<Player[]>([])
  const [editing, setEditing] = useState<Player | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [name, setName] = useState('')
  const [alias, setAlias] = useState('')
  const [cedula, setCedula] = useState('')
  const [numeroCamisa, setNumeroCamisa] = useState('')
  const [rotation, setRotation] = useState(0)
  const [photo, setPhoto] = useState<string | null>(null)
  const [photoType, setPhotoType] = useState<string | null>(null)
  const [clearPhoto, setClearPhoto] = useState(false)
  const [photoStamp, setPhotoStamp] = useState(0)
  const [estado, setEstado] = useState('ACTIVO')
  const [filtroCedula, setFiltroCedula] = useState('')
  const [filtroNombre, setFiltroNombre] = useState('')
  const [filtroCamisa, setFiltroCamisa] = useState('')
  const [filtroRefuerzo, setFiltroRefuerzo] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVO')
  const [error, setError] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [fotoAmpliada, setFotoAmpliada] = useState<{ id: string; rotation: number; top: number; left: number } | null>(null)
  const fotoFijaId = useRef<string | null>(null)
  const fotoCerradaEn = useRef(0)
  const writable = canWrite(profile)
  const category = categories.find((item) => item.id === categoryId)
  const equipoPendiente = useRef(equipoInicial)

  useEffect(() => {
    equipoPendiente.current = equipoInicial
  }, [equipoInicial])

  useEffect(() => {
    if (!leagueId || !editionId || !categoryId) {
      setTeams([])
      setTeamId('')
      return
    }
    let vigente = true
    api<Team[]>(`/api/teams?leagueId=${leagueId}&estado=ACTIVO&editionId=${editionId}&categoryId=${categoryId}`)
      .then((items) => {
        if (!vigente) {
          return
        }
        setTeams(items)
        const preferido = equipoPendiente.current?.categoryId === categoryId ? equipoPendiente.current.teamId : ''
        setTeamId(items.find((team) => team.id === preferido)?.id ?? items[0]?.id ?? '')
      })
      .catch((reason: Error) => {
        if (vigente) {
          setError(reason.message)
        }
      })
    return () => {
      vigente = false
    }
  }, [leagueId, editionId, categoryId])

  useEffect(() => {
    if (!editionId) {
      setCategories([])
      setCategoryId('')
      return
    }
    api<Category[]>(`/api/categories?editionId=${editionId}`)
      .then((items) => {
        setCategories(items)
        const preferida = equipoPendiente.current?.categoryId
        setCategoryId(items.find((item) => item.id === preferida)?.id ?? items[0]?.id ?? '')
      })
      .catch((reason: Error) => setError(reason.message))
  }, [editionId])

  useEffect(() => {
    if (!categoryId || !teamId) {
      setEntry(null)
      setRows([])
      return
    }
    api<TeamEntry[]>(`/api/team-entries?categoryId=${categoryId}`)
      .then(async (items) => {
        const found = items.find((item) => item.teamId === teamId) ?? null
        setEntry(found)
        setRows(found ? await api<Player[]>(`/api/players?teamEntryId=${found.id}&estado=TODOS`) : [])
        setPhotoStamp(Date.now())
      })
      .catch((reason: Error) => setError(reason.message))
  }, [categoryId, teamId])

  function reset() {
    setEditing(null)
    setName('')
    setAlias('')
    setCedula('')
    setNumeroCamisa('')
    setRotation(0)
    setPhoto(null)
    setPhotoType(null)
    setClearPhoto(false)
    setEstado('ACTIVO')
  }

  async function reload(nextEntry: TeamEntry) {
    setEntry(nextEntry)
    setRows(await api<Player[]>(`/api/players?teamEntryId=${nextEntry.id}&estado=TODOS`))
    setPhotoStamp(Date.now())
  }

  async function enroll() {
    setError(null)
    try {
      const created = await api<TeamEntry>('/api/team-entries', {
        method: 'POST',
        body: JSON.stringify({ teamId, categoryId }),
      })
      await reload(created)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inscribir el equipo')
    }
  }

  function onPhoto(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    if (!file) {
      return
    }
    if (file.size > 1_500_000) {
      setError('La foto debe pesar menos de 1.5 MB')
      event.target.value = ''
      return
    }
    const reader = new FileReader()
    reader.onload = () => {
      const dataUrl = typeof reader.result === 'string' ? reader.result : null
      const declared = (file.type || dataUrl?.slice(5, dataUrl.indexOf(';')) || '').toLowerCase()
      const type = declared === 'image/jpg' || declared === 'image/pjpeg' ? 'image/jpeg' : declared
      setPhoto(dataUrl)
      setPhotoType(type)
      setClearPhoto(false)
      setError(null)
    }
    reader.readAsDataURL(file)
  }

  useEffect(() => {
    const value = cedula.trim()
    if (!value) {
      return
    }
    let cancelled = false
    const timer = window.setTimeout(() => {
      api<Player>(`/api/players/lookup?cedula=${encodeURIComponent(value)}`)
        .then(async (found) => {
          if (cancelled || !found || found.id === editing?.id) {
            return
          }
          setName(found.name)
          setAlias(found.alias ?? '')
          setNumeroCamisa((current) => current.trim() ? current : String(found.numeroCamisa))
          setRotation(found.rotationDegrees)
          if (!found.hasPhoto) {
            return
          }
          const response = await fetchAutorizado(`/api/players/${found.id}/photo`, { credentials: 'include' })
          if (!response.ok || cancelled) {
            return
          }
          const blob = await response.blob()
          const dataUrl = await new Promise<string>((resolve, reject) => {
            const reader = new FileReader()
            reader.onload = () => resolve(String(reader.result))
            reader.onerror = () => reject(reader.error)
            reader.readAsDataURL(blob)
          })
          if (cancelled) {
            return
          }
          setPhoto(dataUrl)
          setPhotoType(blob.type || 'image/jpeg')
          setClearPhoto(false)
        })
        .catch(() => undefined)
    }, 300)
    return () => {
      cancelled = true
      window.clearTimeout(timer)
    }
  }, [cedula, editing?.id])

  function edit(row: Player) {
    setEditing(row)
    setName(row.name)
    setAlias(row.alias ?? '')
    setCedula(row.cedula)
    setNumeroCamisa(String(row.numeroCamisa))
    setRotation(row.rotationDegrees)
    setPhoto(null)
    setPhotoType(null)
    setClearPhoto(false)
    setEstado(row.estado === 'INACTIVO' ? 'INACTIVO' : 'ACTIVO')
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    if (!entry) {
      return
    }
    setError(null)
    const aliasValue = alias.trim() || aliasFromName(name)
    if (aliasValue !== alias) {
      setAlias(aliasValue)
    }
    const body = {
      teamEntryId: entry.id,
      name,
      alias: aliasValue,
      cedula,
      numeroCamisa: Number(numeroCamisa),
      rotationDegrees: rotation,
      estado,
      photoBase64: photo,
      photoContentType: photoType,
      clearPhoto,
    }
    try {
      if (editing) {
        await api(`/api/players/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
      } else {
        await api('/api/players', { method: 'POST', body: JSON.stringify(body) })
      }
      reset()
      await reload(entry)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar')
    }
  }

  function mostrarFoto(row: Player, event: MouseEvent<HTMLButtonElement>) {
    const rect = event.currentTarget.getBoundingClientRect()
    const size = 220
    let left = rect.right + 10
    if (left + size > window.innerWidth - 12) {
      left = Math.max(12, rect.left - size - 10)
    }
    let top = rect.top - 70
    if (top + size > window.innerHeight - 12) {
      top = Math.max(12, window.innerHeight - size - 12)
    }
    setFotoAmpliada({ id: row.id, rotation: row.rotationDegrees, top, left })
  }

  async function cambiarHabilitado(row: Player, habilitado: boolean) {
    const anterior = row.habilitado
    setRows((current) => current.map((item) => item.id === row.id ? { ...item, habilitado } : item))
    setError(null)
    try {
      const actualizado = await api<Player>(`/api/players/${row.id}/habilitado`, {
        method: 'PATCH',
        body: JSON.stringify({ habilitado }),
      })
      setRows((current) => current.map((item) => item.id === row.id ? { ...item, habilitado: actualizado.habilitado } : item))
    } catch (reason) {
      setRows((current) => current.map((item) => item.id === row.id ? { ...item, habilitado: anterior } : item))
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar')
    }
  }

  async function remove(row: Player) {
    if (!entry) {
      return
    }
    setError(null)
    try {
      await api(`/api/players/${row.id}`, { method: 'DELETE' })
      if (editing?.id === row.id) {
        reset()
      }
      await reload(entry)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar')
    }
  }

  const preview = photo ?? (editing?.hasPhoto && !clearPhoto ? `/api/players/${editing.id}/photo?v=${photoStamp}` : null)
  const cedulaBuscada = filtroCedula.trim().toLowerCase()
  const nombreBuscado = filtroNombre.trim().toLowerCase()
  const camisaBuscada = filtroCamisa.trim()
  const visibles = rows.filter((row) => {
    if (filtroEstado && row.estado !== filtroEstado) return false
    if (cedulaBuscada && !row.cedula.toLowerCase().includes(cedulaBuscada)) return false
    if (nombreBuscado && !row.name.toLowerCase().includes(nombreBuscado)) return false
    if (camisaBuscada && !String(row.numeroCamisa).includes(camisaBuscada)) return false
    if (filtroRefuerzo === 'SI' && !row.reemplazo) return false
    if (filtroRefuerzo === 'NO' && row.reemplazo) return false
    return true
  })

  async function descargarJugadores() {
    if (!editionId || !categoryId) return
    setOcupado(true)
    setError(null)
    try {
      const params = new URLSearchParams({ editionId, categoryId })
      const response = await fetchAutorizado(`/api/reportes/jugadores-por-equipo?${params.toString()}`, { credentials: 'include', headers: encabezadoLiga() })
      if (!response.ok) {
        const body = await response.json().catch(() => ({ error: 'No se pudo descargar el PDF' }))
        throw new Error(body.error ?? 'No se pudo descargar el PDF')
      }
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      const enlace = document.createElement('a')
      enlace.href = url
      enlace.download = 'JUGADORES-POR-EQUIPO.pdf'
      enlace.click()
      URL.revokeObjectURL(url)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'No se pudo descargar el PDF')
    } finally {
      setOcupado(false)
    }
  }

  return (
    <section className="catalog">
      <div className="reloj-descargas">
        <span className="reloj-botones">
          {puedeFuncionalidad('jugadores:reporte-pdf') && (
          <button type="button" className="con-icono descarga-pdf" disabled={!editionId || !categoryId || ocupado} onClick={() => void descargarJugadores()}>
            <IconoPdf />
            JUGADORES POR EQUIPO
          </button>
          )}
        </span>
      </div>
      {!editionId && <p>Selecciona una edición.</p>}
      <label>
        Categoría
        <select value={categoryId} onChange={(event) => { setCategoryId(event.target.value); reset() }}>
          {categories.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
        </select>
      </label>
      <label>
        Equipo
        <select value={teamId} onChange={(event) => { setTeamId(event.target.value); reset() }}>
          {teams.map((team) => <option key={team.id} value={team.id}>{team.name}</option>)}
        </select>
      </label>
      <form className="filtros filtros-linea" onSubmit={(event) => event.preventDefault()}>
        <label>
          Nº de camisa
          <input value={filtroCamisa} onChange={(event) => setFiltroCamisa(event.target.value)} />
        </label>
        <label>
          Cédula
          <input value={filtroCedula} onChange={(event) => setFiltroCedula(event.target.value)} />
        </label>
        <label>
          Nombre
          <input value={filtroNombre} onChange={(event) => setFiltroNombre(event.target.value)} />
        </label>
        <label>
          Refuerzo
          <select value={filtroRefuerzo} onChange={(event) => setFiltroRefuerzo(event.target.value)}>
            <option value="">Todos</option>
            <option value="SI">Sí</option>
            <option value="NO">No</option>
          </select>
        </label>
        <label>
          Estado
          <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
            <option value="ACTIVO">Activo</option>
            <option value="INACTIVO">Inactivo</option>
            <option value="">Todos</option>
          </select>
        </label>
      </form>
      {category && <p>Máximo de jugadores: {category.maxPlayers}. Inscritos: {rows.filter((row) => row.estado === 'ACTIVO').length}.</p>}
      {categoryId && teamId && !entry && (
        <p>
          Este equipo no está inscrito en la categoría.
          {writable && puedeFuncionalidad('jugadores:inscribir') && <button type="button" onClick={enroll}>Inscribir</button>}
        </p>
      )}
      {entry && (
        <table>
          <thead>
            <tr>
              <th className="numero">Nº</th>
              <th>Habilitado</th>
              <th>Foto</th>
              <th>Cédula</th>
              <th>Nº de camisa</th>
              <th>Nombre</th>
              <th>Alias</th>
              <th>Refuerzo</th>
              <th>Estado</th>
              {writable && <th></th>}
            </tr>
          </thead>
          <tbody>
            {visibles.map((row, index) => (
              <tr key={row.id}>
                <td className="numero">{index + 1}</td>
                <td className="habilitado">
                  <input
                    type="checkbox"
                    checked={row.habilitado}
                    disabled={!writable}
                    aria-label={`Habilitado ${row.name}`}
                    onChange={(event) => { void cambiarHabilitado(row, event.target.checked) }}
                  />
                </td>
                <td>
                  {row.hasPhoto && (
                    <button
                      type="button"
                      className="foto-jugador"
                      aria-label={`Ampliar foto de ${row.name}`}
                      onMouseEnter={(event) => {
                        if (fotoFijaId.current === row.id || Date.now() - fotoCerradaEn.current < 400) return
                        fotoFijaId.current = null
                        mostrarFoto(row, event)
                      }}
                      onMouseLeave={() => {
                        if (fotoFijaId.current) return
                        setFotoAmpliada(null)
                      }}
                      onClick={(event) => {
                        if (fotoFijaId.current === row.id) {
                          fotoFijaId.current = null
                          fotoCerradaEn.current = Date.now()
                          setFotoAmpliada(null)
                          return
                        }
                        fotoFijaId.current = row.id
                        mostrarFoto(row, event)
                      }}
                    >
                      <img
                        className="player-photo"
                        alt=""
                        src={`/api/players/${row.id}/photo?v=${photoStamp}-${row.rotationDegrees}`}
                        style={{ transform: `rotate(${row.rotationDegrees}deg)` }}
                      />
                    </button>
                  )}
                </td>
                <td>{row.cedula}</td>
                <td>{row.numeroCamisa}</td>
                <td>{row.name}</td>
                <td>{row.alias}</td>
                <td>{row.reemplazo ? 'Sí' : 'No'}</td>
                <td>{row.estado === 'INACTIVO' ? 'Inactivo' : 'Activo'}</td>
                {writable && (
                  <td className="actions">
                    {puedeFuncionalidad('jugadores:editar') && <button type="button" onClick={() => edit(row)}>Editar</button>}
                    {row.estado !== 'INACTIVO' && puedeFuncionalidad('jugadores:inactivar') && <button type="button" className="ghost" onClick={() => remove(row)}>Inactivar</button>}
                  </td>
                )}
              </tr>
            ))}
            {visibles.length === 0 && <tr><td colSpan={writable ? 10 : 9}>No hay jugadores.</td></tr>}
          </tbody>
        </table>
      )}
      {fotoAmpliada && (
        <img
          className="player-photo ampliada"
          alt=""
          src={`/api/players/${fotoAmpliada.id}/photo?v=${photoStamp}-${fotoAmpliada.rotation}`}
          style={{ transform: `rotate(${fotoAmpliada.rotation}deg)`, top: fotoAmpliada.top, left: fotoAmpliada.left }}
          role="button"
          aria-label="Cerrar foto"
          onClick={() => {
            fotoFijaId.current = null
            fotoCerradaEn.current = Date.now()
            setFotoAmpliada(null)
          }}
        />
      )}
      {writable && entry && (editing ? puedeFuncionalidad('jugadores:editar') || puedeFuncionalidad('jugadores:guardar') : puedeFuncionalidad('jugadores:guardar')) && (
        <form ref={formEdicion} onSubmit={onSubmit}>
          <h2>{editing ? 'Editar jugador' : 'Nuevo jugador'}</h2>
          <label>Cédula<input value={cedula} maxLength={30} onChange={(event) => setCedula(event.target.value)} required /></label>
          <label>
            Nombre
            <input
              value={name}
              onChange={(event) => setName(event.target.value)}
              onBlur={(event) => {
                if (!alias.trim()) {
                  const suggested = aliasFromName(event.target.value)
                  if (suggested) {
                    setAlias(suggested)
                  }
                }
              }}
              required
            />
          </label>
          <label>Alias<input value={alias} onChange={(event) => setAlias(event.target.value)} /></label>
          <label>Número de camisa<input type="number" min={0} value={numeroCamisa} onChange={(event) => setNumeroCamisa(event.target.value)} required /></label>
          {editing && <p>Refuerzo: {editing.reemplazo ? 'Sí' : 'No'}</p>}
          <label>
            Estado
            <select value={estado} onChange={(event) => setEstado(event.target.value)}>
              <option value="ACTIVO">Activo</option>
              <option value="INACTIVO">Inactivo</option>
            </select>
          </label>
          <label>
            Foto
            <input key={editing?.id ?? 'nuevo'} type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={onPhoto} />
          </label>
          {preview && (
            <img className="player-photo preview" alt="" src={preview} style={{ transform: `rotate(${rotation}deg)` }} />
          )}
          <div className="actions">
            {puedeFuncionalidad('jugadores:girar') && <button type="button" className="ghost" onClick={() => setRotation((value) => (value + 90) % 360)}>Girar</button>}
            {editing?.hasPhoto && (
              <label className="check">
                <input type="checkbox" checked={clearPhoto} onChange={(event) => setClearPhoto(event.target.checked)} />
                Quitar foto
              </label>
            )}
          </div>
          <div className="actions">
            {puedeFuncionalidad('jugadores:guardar') && <button type="submit">Guardar</button>}
            {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
          </div>
          {error && <p className="down">{error}</p>}
        </form>
      )}
    </section>
  )
}

