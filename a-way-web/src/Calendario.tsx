import { useEffect, useRef, useState, type ChangeEvent } from 'react'
import { api, encabezadoLiga, fetchAutorizado } from './api'
import { FechaCampo } from './Fecha'
import { IconoPdf } from './DescargarImagen'
import { puedeFuncionalidad } from './funcionalidades'

type Profile = {
  master: boolean
  memberships: { role: string }[]
}

type Category = {
  id: string
  name: string
}

type Grupo = {
  id: string
  nombre: string
}

type Partido = {
  id: string
  orden: number
  textoLocal: string
  textoVisita: string
  fecha: string | null
}

type Jornada = {
  id: string
  numero: number
  nombre: string
  fecha: string | null
  partidos: Partido[]
}

type Panel = {
  categoryId: string
  categoryName: string
  groupId: string | null
  grupos: Grupo[]
  jornadas: Jornada[]
}

function canWrite(profile: Profile) {
  return profile.master || profile.memberships.some((item) => item.role === 'ADMINISTRATIVO' || item.role === 'ASISTENTE')
}

function fechaEfectiva(partido: Partido, jornada: Jornada) {
  return partido.fecha ?? jornada.fecha
}

function filtrarJornadas(jornadas: Jornada[], desde: string) {
  if (!desde) {
    return jornadas
  }
  return jornadas
    .map((jornada) => ({
      ...jornada,
      partidos: jornada.partidos.filter((partido) => {
        const fecha = fechaEfectiva(partido, jornada)
        return Boolean(fecha && fecha >= desde)
      }),
    }))
    .filter((jornada) => jornada.partidos.length > 0)
}

function nombreArchivo(parte: string) {
  return parte.replace(/[\\/:*?"<>|]+/g, ' ').replace(/\s+/g, ' ').trim()
}

export function CalendarioScreen({
  profile,
  editionId,
  editionName,
}: {
  profile: Profile
  editionId: string
  editionName: string
}) {
  const [categories, setCategories] = useState<Category[]>([])
  const [categoryId, setCategoryId] = useState('')
  const [groupId, setGroupId] = useState('')
  const [verTodos, setVerTodos] = useState(false)
  const [fechaDesde, setFechaDesde] = useState('')
  const [panel, setPanel] = useState<Panel | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [equiposSinMatch, setEquiposSinMatch] = useState<string[]>([])
  const [ocupado, setOcupado] = useState(false)
  const solicitud = useRef(0)
  const archivoRef = useRef<HTMLInputElement>(null)
  const writable = canWrite(profile)
  const grupoActual = verTodos ? '' : (groupId || panel?.groupId || '')
  const jornadasVisibles = filtrarJornadas(panel?.jornadas ?? [], fechaDesde)

  function publicar(promesa: Promise<Panel>) {
    const marca = ++solicitud.current
    return promesa.then((siguiente) => {
      if (marca === solicitud.current) {
        setPanel(siguiente)
      }
      return siguiente
    })
  }

  function conGrupo(path: string) {
    const separador = path.includes('?') ? '&' : '?'
    if (verTodos) {
      return `${path}${separador}todos=true`
    }
    if (!grupoActual) {
      return path
    }
    return `${path}${separador}groupId=${grupoActual}`
  }

  useEffect(() => {
    if (!editionId) {
      setCategories([])
      setCategoryId('')
      setGroupId('')
      setVerTodos(false)
      setFechaDesde('')
      return
    }
    api<Category[]>(`/api/categories?editionId=${editionId}`)
      .then((items) => {
        setCategories(items)
        setCategoryId(items[0]?.id ?? '')
        setGroupId('')
        setVerTodos(false)
        setFechaDesde('')
      })
      .catch((reason: Error) => setError(reason.message))
  }, [editionId])

  useEffect(() => {
    if (!categoryId) {
      setPanel(null)
      return
    }
    const marca = ++solicitud.current
    const query = verTodos ? '&todos=true' : (groupId ? `&groupId=${groupId}` : '')
    api<Panel>(`/api/calendario?categoryId=${categoryId}${query}`)
      .then((siguiente) => {
        if (marca === solicitud.current) {
          setPanel(siguiente)
        }
      })
      .catch((reason: Error) => setError(reason.message))
  }, [categoryId, groupId, verTodos])

  async function ejecutar(path: string, method: string, body?: unknown) {
    setError(null)
    setEquiposSinMatch([])
    try {
      await publicar(api<Panel>(path, {
        method,
        body: body === undefined ? undefined : JSON.stringify(body),
      }))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo completar la operación')
    }
  }

  async function onFile(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file || !categoryId || !grupoActual) {
      return
    }
    setError(null)
    setEquiposSinMatch([])
    const body = new FormData()
    body.append('archivo', file)
    try {
      const response = await fetchAutorizado(`/api/calendario/cargar?categoryId=${categoryId}&groupId=${grupoActual}`, {
        method: 'POST',
        credentials: 'include',
        headers: encabezadoLiga(),
        body,
      })
      const payload = await response.json().catch(() => ({})) as { error?: string; equipos?: string[] } & Partial<Panel>
      if (!response.ok) {
        setEquiposSinMatch(Array.isArray(payload.equipos) ? payload.equipos : [])
        throw new Error(typeof payload.error === 'string' ? payload.error : 'No se pudo cargar el archivo')
      }
      setPanel(payload as Panel)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo cargar el archivo')
    }
  }

  async function descargarPdf() {
    if (!categoryId || jornadasVisibles.length === 0) return
    setOcupado(true)
    setError(null)
    try {
      const params = new URLSearchParams({ categoryId })
      if (verTodos) params.set('todos', 'true')
      else if (grupoActual) params.set('groupId', grupoActual)
      if (fechaDesde) params.set('desde', fechaDesde)
      const response = await fetchAutorizado(`/api/reportes/calendario?${params.toString()}`, { credentials: 'include', headers: encabezadoLiga() })
      if (!response.ok) {
        const body = await response.json().catch(() => ({ error: 'No se pudo descargar el PDF' }))
        throw new Error(body.error ?? 'No se pudo descargar el PDF')
      }
      const blob = await response.blob()
      const url = URL.createObjectURL(blob)
      const enlace = document.createElement('a')
      enlace.href = url
      const categoria = panel?.categoryName
        || categories.find((item) => item.id === categoryId)?.name
        || ''
      enlace.download = `${nombreArchivo(['CALENDARIO', editionName, categoria].filter(Boolean).join(' '))}.pdf`
      enlace.click()
      URL.revokeObjectURL(url)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'No se pudo descargar el PDF')
    } finally {
      setOcupado(false)
    }
  }

  const hayCalendario = (panel?.jornadas.length ?? 0) > 0
  const hayGrupos = (panel?.grupos.length ?? 0) > 0
  const puedeCargar = writable && Boolean(grupoActual) && hayGrupos && !hayCalendario

  return (
    <section className="catalog">
      {error && <p className="down">{error}</p>}
      {equiposSinMatch.length > 0 && (
        <ul className="down equipos-sin-match">
          {equiposSinMatch.map((equipo) => <li key={equipo}>{equipo}</li>)}
        </ul>
      )}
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
                setVerTodos(false)
                setEquiposSinMatch([])
                setError(null)
              }}
            >
              {categories.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
            </select>
          </label>
          <label>
            Grupo
            <select
              value={verTodos ? '' : grupoActual}
              onChange={(event) => {
                const value = event.target.value
                setVerTodos(value === '')
                setGroupId(value)
                setEquiposSinMatch([])
                setError(null)
              }}
            >
              <option value="">Todos</option>
              {(panel?.grupos ?? []).map((item) => (
                <option key={item.id} value={item.id}>{item.nombre}</option>
              ))}
            </select>
          </label>
          <label>
            Fecha desde
            <FechaCampo value={fechaDesde || null} onChange={(fecha) => setFechaDesde(fecha ?? '')} ariaLabel="Fecha desde" />
          </label>
          {puedeFuncionalidad('calendario:pdf') && (
          <button
            type="button"
            className="con-icono descarga-pdf"
            disabled={!categoryId || jornadasVisibles.length === 0 || ocupado}
            onClick={() => void descargarPdf()}
          >
            <IconoPdf />
            Descargar PDF
          </button>
          )}
          {writable && categoryId && (
            <div className="actions">
              {puedeFuncionalidad('calendario:generar') && (
              <button type="button" onClick={() => ejecutar(conGrupo('/api/calendario/generar'), 'POST', { categoryId })}>
                Generar calendario
              </button>
              )}
              <input ref={archivoRef} type="file" accept=".xlsx" hidden onChange={onFile} />
              {puedeFuncionalidad('calendario:cargar') && (
              <button type="button" disabled={!puedeCargar} onClick={() => archivoRef.current?.click()}>
                Cargar calendario predefinido
              </button>
              )}
              {hayCalendario && puedeFuncionalidad('calendario:inactivar') && (
                <button
                  type="button"
                  className="ghost"
                  onClick={() => ejecutar(conGrupo(`/api/calendario?categoryId=${categoryId}`), 'DELETE')}
                >
                  Inactivar calendario
                </button>
              )}
            </div>
          )}
        </form>
      )}
      {panel && !hayGrupos && <p>Crea los grupos de la categoría antes de armar el calendario.</p>}
      {panel && hayGrupos && !hayCalendario && verTodos && (
        <p>No hay calendario para esta categoría.</p>
      )}
      {panel && hayGrupos && !hayCalendario && !verTodos && (
        <p>No hay calendario para este grupo. Carga el archivo predefinido o genera el calendario de la categoría.</p>
      )}
      {panel && hayCalendario && jornadasVisibles.length === 0 && (
        <p>No hay partidos a partir de la fecha seleccionada.</p>
      )}
      {panel && jornadasVisibles.length > 0 && (
        <div className="calendario">
          {jornadasVisibles.map((jornada) => (
            <article key={jornada.id} className="jornada">
              <header>
                <h2>{jornada.nombre}</h2>
                <label>
                  Fecha
                  <FechaCampo
                    value={jornada.fecha}
                    disabled={!writable}
                    ariaLabel={`Fecha de ${jornada.nombre}`}
                    onChange={(fecha) => ejecutar(conGrupo(`/api/calendario/jornada/${jornada.id}`), 'PUT', { fecha })}
                  />
                </label>
              </header>
              <table>
                <thead>
                  <tr>
                    <th>Local</th>
                    <th>Visita</th>
                    <th>Fecha</th>
                  </tr>
                </thead>
                <tbody>
                  {jornada.partidos.map((partido) => (
                    <tr key={partido.id}>
                      <td>{partido.textoLocal}</td>
                      <td>{partido.textoVisita}</td>
                      <td>
                        <FechaCampo
                          ariaLabel={`Fecha de ${partido.textoLocal} contra ${partido.textoVisita}`}
                          value={partido.fecha ?? jornada.fecha}
                          disabled={!writable}
                          onChange={(fecha) => ejecutar(conGrupo(`/api/calendario/partido/${partido.id}`), 'PUT', { fecha })}
                        />
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </article>
          ))}
        </div>
      )}
    </section>
  )
}
