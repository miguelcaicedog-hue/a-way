import { useEffect, useState, type ChangeEvent } from 'react'
import { api, encabezadoLiga, fetchAutorizado } from './api'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'

type Profile = {
  master: boolean
  memberships: { role: string }[]
}

type Archivo = {
  id: string
  nombreArchivo: string
  fechaCreacion: string
}

type Equipo = {
  id: string
  numeroFila: number
  categoria: string
  nombreEquipo: string
  seleccionado: boolean
  resultado: string | null
  detalle: string | null
}

type Detalle = {
  id: string
  nombreArchivo: string
  equipos: Equipo[]
}

type EquipoInscrito = {
  id: string
  name: string
  categorias?: { id: string; nombre: string }[]
}

type Jugador = {
  id: string
  cedula: string | null
  nombre: string | null
  alias: string | null
  numeroCamisa: string | null
  numeroCamisaReemplazo: string | null
  cargado: boolean
  existente: boolean
  fotoCargada: boolean
  tieneFoto: boolean
  motivo: string | null
}

function canWrite(profile: Profile) {
  return profile.master || profile.memberships.some((membership) => membership.role === 'ADMINISTRATIVO' || membership.role === 'ASISTENTE')
}

function FotoVacia({ grande = false }: { grande?: boolean }) {
  return (
    <span className={grande ? 'player-photo preview vacio' : 'player-photo vacio'} aria-label="Sin foto">
      <svg viewBox="0 0 64 64" aria-hidden="true">
        <circle cx="32" cy="22" r="10" fill="none" stroke="currentColor" strokeWidth="3" />
        <path d="M14 54c2.5-11 8.5-16 18-16s15.5 5 18 16" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" />
      </svg>
    </span>
  )
}

function fechaCarga(valor: string) {
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) {
    return valor
  }
  return fecha.toLocaleString('es-EC', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  })
}

function plano(value: string) {
  return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().toLowerCase()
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

export function RefuerzoScreen({ profile, leagueId, editionId, onAbrirPlantel }: { profile: Profile; leagueId: string; editionId: string; onAbrirPlantel: (equipo: { categoryId: string; teamId: string }) => void }) {
  const [archivos, setArchivos] = useState<Archivo[]>([])
  const [detalle, setDetalle] = useState<Detalle | null>(null)
  const [abierto, setAbierto] = useState<string | null>(null)
  const [jugadores, setJugadores] = useState<Jugador[]>([])
  const [error, setError] = useState<string | null>(null)
  const [procesando, setProcesando] = useState(false)
  const [progreso, setProgreso] = useState<{ hecho: number; total: number; nombre: string } | null>(null)
  const [revision, setRevision] = useState<Equipo | null>(null)
  const [comprobando, setComprobando] = useState(false)
  const [avisoFotos, setAvisoFotos] = useState<string | null>(null)
  const [editor, setEditor] = useState<Jugador | null>(null)
  const formEdicion = useFocoEdicion(editor?.id ?? null)
  const [formJugador, setFormJugador] = useState({ cedula: '', nombre: '', alias: '', numeroCamisa: '', numeroCamisaReemplazo: '' })
  const [fotoJugador, setFotoJugador] = useState<File | null>(null)
  const [guardando, setGuardando] = useState(false)
  const [mensaje, setMensaje] = useState<string | null>(null)
  const [fotoMarca, setFotoMarca] = useState(0)
  const [vistaFoto, setVistaFoto] = useState<string | null>(null)
  const [inscritos, setInscritos] = useState<EquipoInscrito[]>([])
  const writable = canWrite(profile)

  async function abrir(id: string) {
    const body = await api<Detalle>(`/api/refuerzos/${id}`)
    setDetalle(body)
    setAbierto(null)
    setJugadores([])
  }

  useEffect(() => {
    setArchivos([])
    setDetalle(null)
    setAbierto(null)
    setJugadores([])
    setRevision(null)
    setEditor(null)
    if (!leagueId || !editionId) {
      return
    }
    let vigente = true
    api<Archivo[]>(`/api/refuerzos?leagueId=${leagueId}&editionId=${editionId}`)
      .then(async (items) => {
        if (!vigente) {
          return
        }
        setArchivos(items)
        if (items[0]) {
          const body = await api<Detalle>(`/api/refuerzos/${items[0].id}`)
          if (vigente) {
            setDetalle(body)
          }
        }
      })
      .catch((reason: Error) => {
        if (vigente) {
          setError(reason.message)
        }
      })
    return () => {
      vigente = false
    }
  }, [leagueId, editionId])

  useEffect(() => {
    if (!leagueId || !editionId) {
      setInscritos([])
      return
    }
    let vigente = true
    api<EquipoInscrito[]>(`/api/teams?leagueId=${leagueId}&editionId=${editionId}&estado=ACTIVO`)
      .then((items) => {
        if (vigente) {
          setInscritos(items)
        }
      })
      .catch(() => {
        if (vigente) {
          setInscritos([])
        }
      })
    return () => {
      vigente = false
    }
  }, [leagueId, editionId])

  async function onFile(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file || !leagueId || !editionId) {
      return
    }
    setError(null)
    const body = new FormData()
    body.append('archivo', file)
    try {
      const response = await fetchAutorizado(`/api/refuerzos?leagueId=${leagueId}&editionId=${editionId}`, {
        method: 'POST',
        credentials: 'include',
        headers: encabezadoLiga(),
        body,
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        throw new Error(typeof payload.error === 'string' ? payload.error : 'No se pudo cargar el archivo')
      }
      setDetalle(payload as Detalle)
      setArchivos(await api<Archivo[]>(`/api/refuerzos?leagueId=${leagueId}&editionId=${editionId}`))
      setAbierto(null)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo cargar el archivo')
    }
  }

  async function marcar(equipo: Equipo, seleccionado: boolean) {
    setError(null)
    try {
      const saved = await api<Equipo>(`/api/refuerzos/equipos/${equipo.id}/seleccion`, {
        method: 'PUT',
        body: JSON.stringify({ seleccionado }),
      })
      setDetalle((current) => current && ({
        ...current,
        equipos: current.equipos.map((item) => item.id === saved.id ? saved : item),
      }))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo actualizar la selección')
    }
  }

  function plantelDe(equipo: Equipo) {
    const categoria = plano(equipo.categoria)
    const team = inscritos.find((item) => plano(item.name) === plano(equipo.nombreEquipo))
    const cat = team?.categorias?.find((item) => plano(item.nombre) === categoria)
    if (!team || !cat) {
      return null
    }
    return { teamId: team.id, categoryId: cat.id }
  }

  function nombresEquipo(equipo: Equipo) {
    const categoria = plano(equipo.categoria)
    const deCategoria = inscritos
      .filter((team) => (team.categorias ?? []).some((item) => plano(item.nombre) === categoria))
      .map((team) => team.name)
    const base = (deCategoria.length ? deCategoria : inscritos.map((team) => team.name)).slice().sort((a, b) => a.localeCompare(b, 'es'))
    if (!base.includes(equipo.nombreEquipo)) {
      return [equipo.nombreEquipo, ...base]
    }
    return base
  }

  async function renombrar(equipo: Equipo, nombreEquipo: string) {
    if (!nombreEquipo || nombreEquipo === equipo.nombreEquipo) {
      return
    }
    setError(null)
    try {
      const saved = await api<Equipo>(`/api/refuerzos/equipos/${equipo.id}/nombre`, {
        method: 'PUT',
        body: JSON.stringify({ nombreEquipo }),
      })
      setDetalle((current) => current && ({
        ...current,
        equipos: current.equipos.map((item) => item.id === saved.id ? saved : item),
      }))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo cambiar el nombre del equipo')
    }
  }

  async function verJugadores(equipo: Equipo) {
    if (abierto === equipo.id) {
      setAbierto(null)
      return
    }
    setAbierto(equipo.id)
    try {
      setJugadores(await api<Jugador[]>(`/api/refuerzos/equipos/${equipo.id}/jugadores`))
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudieron leer los jugadores')
    }
  }

  function abrirEditor(jugador: Jugador) {
    setEditor(jugador)
    setFotoJugador(null)
    setVistaFoto(null)
    setFormJugador({
      cedula: jugador.cedula ?? '',
      nombre: jugador.nombre ?? '',
      alias: jugador.alias || aliasFromName(jugador.nombre ?? ''),
      numeroCamisa: jugador.numeroCamisa ?? '',
      numeroCamisaReemplazo: jugador.numeroCamisaReemplazo ?? '',
    })
  }

  function cambiarNombre(nombre: string) {
    setFormJugador((current) => {
      const anterior = aliasFromName(current.nombre)
      const sugerido = aliasFromName(nombre)
      const alias = !current.alias || current.alias === anterior ? sugerido : current.alias
      return { ...current, nombre, alias }
    })
  }

  async function guardarJugador() {
    if (!editor || !detalle) {
      return
    }
    setError(null)
    setGuardando(true)
    const body = new FormData()
    body.append('cedula', formJugador.cedula.trim())
    body.append('nombre', formJugador.nombre.trim())
    body.append('alias', formJugador.alias.trim())
    body.append('numeroCamisa', formJugador.numeroCamisa.trim())
    body.append('numeroCamisaReemplazo', formJugador.numeroCamisaReemplazo.trim())
    if (fotoJugador) {
      body.append('foto', fotoJugador)
    }
    try {
      const response = await fetchAutorizado(`/api/refuerzos/jugadores/${editor.id}`, {
        method: 'PUT',
        credentials: 'include',
        headers: encabezadoLiga(),
        body,
      })
      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        throw new Error(typeof payload.error === 'string' ? payload.error : 'No se pudo guardar el jugador')
      }
      const saved = payload as Jugador
      setJugadores((current) => current.map((item) => item.id === saved.id ? saved : item))
      setDetalle(await api<Detalle>(`/api/refuerzos/${detalle.id}`))
      setFotoMarca((current) => current + 1)
      setMensaje('Grabado OK')
      setEditor(null)
      setVistaFoto(null)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar el jugador')
    } finally {
      setGuardando(false)
    }
  }

  async function procesar(forzar = false) {
    if (!detalle) {
      return
    }
    const pendientes = detalle.equipos.filter((equipo) => equipo.seleccionado && equipo.resultado !== 'OK')
    if (pendientes.length === 0) {
      setError('No hay equipos pendientes para procesar')
      return
    }
    setError(null)
    setAvisoFotos(null)
    if (!forzar) {
      setComprobando(true)
      try {
        const acceso = await api<{ acceso: boolean; mensaje: string | null }>(`/api/refuerzos/${detalle.id}/acceso-fotos`, {
          method: 'POST',
          headers: { 'X-Funcionalidad': 'refuerzos:procesar' },
          body: JSON.stringify({ equipoIds: pendientes.map((equipo) => equipo.id) }),
        })
        if (!acceso.acceso) {
          setAvisoFotos(acceso.mensaje ?? 'No hay acceso a las fotos de Google Drive.')
          return
        }
      } catch (reason) {
        setError(reason instanceof Error ? reason.message : 'No se pudo comprobar el acceso a las fotos')
        return
      } finally {
        setComprobando(false)
      }
    }
    setProcesando(true)
    setAbierto(null)
    setJugadores([])
    setProgreso({ hecho: 0, total: pendientes.length, nombre: pendientes[0].nombreEquipo })
    try {
      for (let index = 0; index < pendientes.length; index += 1) {
        const equipo = pendientes[index]
        setProgreso({ hecho: index, total: pendientes.length, nombre: equipo.nombreEquipo })
        const saved = await api<Equipo>(`/api/refuerzos/equipos/${equipo.id}/procesar`, {
          method: 'POST',
          headers: { 'X-Funcionalidad': forzar ? 'refuerzos:procesar-forzado' : 'refuerzos:procesar' },
        })
        setDetalle((current) => current && ({
          ...current,
          equipos: current.equipos.map((item) => item.id === saved.id ? saved : item),
        }))
        setProgreso({ hecho: index + 1, total: pendientes.length, nombre: equipo.nombreEquipo })
      }
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo procesar')
    } finally {
      setProcesando(false)
      setProgreso(null)
    }
  }

  useEffect(() => {
    if (!revision && !avisoFotos && !editor) {
      return
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setRevision(null)
        setAvisoFotos(null)
        setEditor(null)
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [revision, avisoFotos, editor])

  if (!leagueId || !editionId) {
    return <p>Selecciona una liga y una edición.</p>
  }

  const equipoAbierto = detalle?.equipos.find((equipo) => equipo.id === abierto)
  const todosProcesados = detalle != null && detalle.equipos.length > 0 && detalle.equipos.every((equipo) => equipo.resultado === 'OK')
  const sinProcesar = detalle != null && detalle.equipos.every((equipo) => equipo.resultado !== 'OK')

  async function eliminarArchivo() {
    if (!detalle || !sinProcesar || !leagueId || !editionId) {
      return
    }
    if (!window.confirm('¿Inactivar el archivo cargado?')) {
      return
    }
    setError(null)
    try {
      await api<void>(`/api/refuerzos/${detalle.id}`, { method: 'DELETE' })
      const items = await api<Archivo[]>(`/api/refuerzos?leagueId=${leagueId}&editionId=${editionId}`)
      setArchivos(items)
      setAbierto(null)
      setJugadores([])
      setRevision(null)
      setEditor(null)
      if (items[0]) {
        await abrir(items[0].id)
      } else {
        setDetalle(null)
      }
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar el archivo')
    }
  }

  return (
    <section className="catalog">
      {mensaje && <p className="ok">{mensaje}</p>}
      {!editor && error && <p className="down">{error}</p>}
      {writable && puedeFuncionalidad('refuerzos:cargar') && (
        <label>
          Archivo de refuerzos
          <input type="file" accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" onChange={onFile} />
        </label>
      )}
      {archivos.length > 0 && (
        <label>
          Archivo cargado
          <select value={detalle?.id ?? ''} onChange={(event) => abrir(event.target.value)}>
            {[...archivos]
              .sort((a, b) => new Date(b.fechaCreacion).getTime() - new Date(a.fechaCreacion).getTime())
              .map((archivo) => (
                <option key={archivo.id} value={archivo.id}>{fechaCarga(archivo.fechaCreacion)} — {archivo.nombreArchivo}</option>
              ))}
          </select>
        </label>
      )}
      {detalle && (
        <>
          <table>
            <thead>
              <tr>
                {writable && <th></th>}
                <th className="numero">Nº</th>
                <th>Equipo</th>
                <th>Categoría</th>
                <th>Resultado</th>
                <th>Detalle</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {detalle.equipos.map((equipo, index) => (
                <tr key={equipo.id}>
                  {writable && (
                    <td>
                      <input
                        type="checkbox"
                        checked={equipo.seleccionado}
                        disabled={procesando || equipo.resultado === 'OK'}
                        onChange={(event) => marcar(equipo, event.target.checked)}
                      />
                    </td>
                  )}
                  <td className="numero">{index + 1}</td>
                  <td>
                    <div className="equipo-nombre">
                      {writable && equipo.resultado !== 'OK' ? (
                        <select
                          aria-label={`Nombre de ${equipo.nombreEquipo}`}
                          value={equipo.nombreEquipo}
                          disabled={procesando}
                          onChange={(event) => renombrar(equipo, event.target.value)}
                        >
                          {nombresEquipo(equipo).map((nombre) => (
                            <option key={nombre} value={nombre}>{nombre}</option>
                          ))}
                        </select>
                      ) : (
                        <button type="button" className="ghost" onClick={() => verJugadores(equipo)}>{equipo.nombreEquipo}</button>
                      )}
                      {writable && equipo.resultado !== 'OK' && (
                        <button type="button" className="ghost" onClick={() => verJugadores(equipo)}>Jugadores</button>
                      )}
                    </div>
                  </td>
                  <td>{equipo.categoria}</td>
                  <td>{equipo.resultado}</td>
                  <td>
                    {equipo.detalle && (
                      <button type="button" className="icono" aria-label={`Ver detalle de ${equipo.nombreEquipo}`} onClick={() => setRevision(equipo)}>
                        <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true">
                          <circle cx="8" cy="8" r="6.25" fill="none" stroke="currentColor" strokeWidth="1.4" />
                          <path d="M8 7.1v4.2" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
                          <circle cx="8" cy="4.6" r="0.8" fill="currentColor" />
                        </svg>
                      </button>
                    )}
                  </td>
                  <td>
                    <button
                      type="button"
                      className="icono"
                      aria-label={`Abrir el plantel de ${equipo.nombreEquipo}`}
                      disabled={!plantelDe(equipo)}
                      onClick={() => {
                        const destino = plantelDe(equipo)
                        if (destino) {
                          onAbrirPlantel(destino)
                        }
                      }}
                    >
                      <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
                        <path d="M3.5 6.2 9.2 4l5.7 2.2v5.2c0 3.6-2.2 6.2-5.7 7.3-3.5-1.1-5.7-3.7-5.7-7.3z" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinejoin="round" />
                        <circle cx="9.2" cy="10.2" r="2.15" fill="none" stroke="currentColor" strokeWidth="1.3" />
                        <path d="M9.2 8.05v4.3M7.05 10.2h4.3" stroke="currentColor" strokeWidth="1.1" strokeLinecap="round" />
                        <path d="M16.2 4.2h4.3V8.5" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
                        <path d="M20.3 4.4 15.2 9.5" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
                      </svg>
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {comprobando && <p>Comprobando el acceso a las fotos…</p>}
          {progreso && (
            <div className="progreso">
              <p>Procesando {Math.min(progreso.hecho + 1, progreso.total)} de {progreso.total}: {progreso.nombre}</p>
              <div className="progreso-pista" role="progressbar" aria-valuemin={0} aria-valuemax={progreso.total} aria-valuenow={progreso.hecho} aria-label="Avance del proceso">
                <div className="progreso-valor" style={{ width: `${progreso.total === 0 ? 0 : (progreso.hecho / progreso.total) * 100}%` }} />
              </div>
            </div>
          )}
          {writable && (
            <div className="actions">
              {puedeFuncionalidad('refuerzos:procesar') && (
              <button type="button" onClick={() => procesar()} disabled={procesando || comprobando || todosProcesados}>
                {procesando ? 'Procesando…' : comprobando ? 'Comprobando…' : 'Procesar'}
              </button>
              )}
              {sinProcesar && puedeFuncionalidad('refuerzos:inactivar-archivo') && (
                <button type="button" className="ghost" onClick={eliminarArchivo} disabled={procesando || comprobando}>
                  Inactivar archivo
                </button>
              )}
            </div>
          )}
          {equipoAbierto && (
            <div className="inscripcion-jugadores">
              <h2>{equipoAbierto.nombreEquipo}</h2>
              {!equipoAbierto.resultado && <p>Este equipo todavía no tiene jugadores cargados. Puedes corregir los datos antes de procesar.</p>}
              {jugadores.length > 0 && (
                <table>
                  <thead>
                    <tr>
                      <th className="numero">Nº</th>
                      <th>Foto</th>
                      <th>Cédula</th>
                      <th>Nº de camisa</th>
                      <th>Reemplaza</th>
                      <th>Nombre</th>
                      <th>Alias</th>
                      <th>Revisar</th>
                      {writable && <th></th>}
                    </tr>
                  </thead>
                  <tbody>
                    {jugadores.map((jugador, index) => (
                      <tr key={jugador.id}>
                        <td className="numero">{index + 1}</td>
                        <td>
                          {jugador.tieneFoto ? (
                            <img className="player-photo" alt="" src={`/api/refuerzos/jugadores/${jugador.id}/foto?v=${fotoMarca}`} />
                          ) : <FotoVacia />}
                        </td>
                        <td>{jugador.cedula}</td>
                        <td>{jugador.numeroCamisa}</td>
                        <td>{jugador.numeroCamisaReemplazo}</td>
                        <td>{jugador.nombre}</td>
                        <td>{jugador.alias}</td>
                        <td className="detalle">{jugador.motivo}</td>
                        {writable && (
                          <td>
                            {puedeFuncionalidad('refuerzos:editar-jugador') && <button type="button" className="ghost" onClick={() => abrirEditor(jugador)}>Editar</button>}
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          )}
          {avisoFotos && (
            <div className="modal-fondo" onClick={() => setAvisoFotos(null)}>
              <div className="modal" role="dialog" aria-modal="true" aria-labelledby="aviso-fotos-titulo" onClick={(event) => event.stopPropagation()}>
                <h2 id="aviso-fotos-titulo">Fotos sin acceso</h2>
                <p className="detalle">{avisoFotos}</p>
                <div className="actions">
                  {puedeFuncionalidad('refuerzos:procesar-forzado') && <button type="button" onClick={() => procesar(true)}>Procesar de todas formas</button>}
                  <button type="button" className="ghost" onClick={() => setAvisoFotos(null)}>Cancelar</button>
                </div>
              </div>
            </div>
          )}
          {editor && (
            <div className="modal-fondo" onClick={() => setEditor(null)}>
              <div className="modal" role="dialog" aria-modal="true" aria-labelledby="editor-jugador-titulo" onClick={(event) => event.stopPropagation()}>
                <h2 id="editor-jugador-titulo">Editar jugador</h2>
                <div className="editor-ficha">
                  {vistaFoto || editor.tieneFoto ? (
                    <img
                      className="player-photo preview"
                      alt=""
                      src={vistaFoto ?? `/api/refuerzos/jugadores/${editor.id}/foto?v=${fotoMarca}`}
                    />
                  ) : <FotoVacia grande />}
                  <form ref={formEdicion} onSubmit={(event) => { event.preventDefault(); void guardarJugador() }}>
                  <label>Cédula<input value={formJugador.cedula} maxLength={30} onChange={(event) => setFormJugador({ ...formJugador, cedula: event.target.value })} required /></label>
                  <label>Nombre<input value={formJugador.nombre} maxLength={200} onChange={(event) => cambiarNombre(event.target.value)} required /></label>
                  <label>Alias<input value={formJugador.alias} maxLength={80} onChange={(event) => setFormJugador({ ...formJugador, alias: event.target.value })} /></label>
                  <label>Número de camisa<input value={formJugador.numeroCamisa} onChange={(event) => setFormJugador({ ...formJugador, numeroCamisa: event.target.value })} required /></label>
                  <label>Número de camiseta a reemplazar<input value={formJugador.numeroCamisaReemplazo} onChange={(event) => setFormJugador({ ...formJugador, numeroCamisaReemplazo: event.target.value })} /></label>
                  <label>
                    Foto
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp,image/gif"
                      onChange={(event) => {
                        const file = event.target.files?.[0] ?? null
                        setFotoJugador(file)
                        setVistaFoto(file ? URL.createObjectURL(file) : null)
                      }}
                    />
                  </label>
                  <p>Al guardar se corrigen los datos. El alta o el reemplazo se aplica con Procesar.</p>
                  <div className="actions">
                    {puedeFuncionalidad('refuerzos:guardar-jugador') && <button type="submit" disabled={guardando}>{guardando ? 'Guardando…' : 'Guardar'}</button>}
                    <button type="button" className="ghost" onClick={() => setEditor(null)}>Cancelar</button>
                  </div>
                  {error && <p className="down">{error}</p>}
                </form>
                </div>
              </div>
            </div>
          )}
          {revision && (
            <div className="modal-fondo" onClick={() => setRevision(null)}>
              <div className="modal" role="dialog" aria-modal="true" aria-labelledby="detalle-titulo" onClick={(event) => event.stopPropagation()}>
                <h2 id="detalle-titulo">{revision.nombreEquipo}</h2>
                <p className="resultado">{revision.resultado}</p>
                <p className="detalle">{revision.detalle}</p>
                <button type="button" onClick={() => setRevision(null)}>Cerrar</button>
              </div>
            </div>
          )}
        </>
      )}
    </section>
  )
}
