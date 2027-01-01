import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react'
import { api } from './api'
import { useFocoEdicion } from './foco'

type Profile = {
  master: boolean
}

type Usuario = {
  id: string
  username: string
  email: string
  displayName: string
  master: boolean
  estado: string
  role: string | null
  hasFoto: boolean
  segundoFactorActivo: boolean
}

type LigaAsignada = {
  id: string
  name: string
  asignada: boolean
}

type LigasUsuario = {
  displayName: string
  role: string | null
  leagues: LigaAsignada[]
}

function etiqueta(estado: string) {
  if (estado === 'INACTIVO') return 'Inactivo'
  if (estado === 'BLOQUEADO') return 'Bloqueado'
  return 'Activo'
}

function etiquetaSegundoFactor(activo: boolean) {
  return activo ? 'Activo' : 'Inactivo'
}

function etiquetaRol(rol: string | null) {
  if (rol === 'ADMINISTRATIVO') return 'Administrativo'
  if (rol === 'ASISTENTE') return 'Asistente'
  return ''
}

function FotoUsuario({ id, hasFoto, stamp }: { id?: string; hasFoto: boolean; stamp: number }) {
  const [falla, setFalla] = useState(false)
  useEffect(() => {
    setFalla(false)
  }, [id, hasFoto, stamp])
  const src = hasFoto && id && !falla ? `/api/usuarios/${id}/foto?v=${stamp}` : '/foto-usuario-default.svg'
  return (
    <img
      className="arbitro-foto"
      alt=""
      src={src}
      onError={() => {
        if (!falla) setFalla(true)
      }}
    />
  )
}

export function UsuariosScreen({ profile, leagueId }: { profile: Profile; leagueId: string }) {
  const [rows, setRows] = useState<Usuario[]>([])
  const [filtroUsuario, setFiltroUsuario] = useState('')
  const [filtroCorreo, setFiltroCorreo] = useState('')
  const [filtroLiga, setFiltroLiga] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVO')
  const [username, setUsername] = useState('')
  const [email, setEmail] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [password, setPassword] = useState('')
  const [estado, setEstado] = useState('ACTIVO')
  const [role, setRole] = useState('ASISTENTE')
  const [foto, setFoto] = useState<string | null>(null)
  const [fotoTipo, setFotoTipo] = useState<string | null>(null)
  const [quitarFoto, setQuitarFoto] = useState(false)
  const [fotoStamp, setFotoStamp] = useState(0)
  const [editing, setEditing] = useState<Usuario | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [error, setError] = useState<string | null>(null)
  const [asignacionId, setAsignacionId] = useState<string | null>(null)
  const [asignacion, setAsignacion] = useState<LigasUsuario | null>(null)
  const [marcadas, setMarcadas] = useState<Set<string>>(new Set())
  const [guardandoLigas, setGuardandoLigas] = useState(false)
  const [desactivandoId, setDesactivandoId] = useState<string | null>(null)

  function url(usuario: string, correo: string, liga: string, estadoFiltro: string) {
    const params = new URLSearchParams({ leagueId })
    if (usuario.trim()) params.set('usuario', usuario.trim())
    if (correo.trim()) params.set('correo', correo.trim())
    if (liga.trim()) params.set('liga', liga.trim())
    if (estadoFiltro) params.set('estado', estadoFiltro)
    return `/api/usuarios?${params.toString()}`
  }

  function cargar(usuario = filtroUsuario, correo = filtroCorreo, liga = filtroLiga, estadoFiltro = filtroEstado) {
    return api<Usuario[]>(url(usuario, correo, liga, estadoFiltro)).then(setRows)
  }

  useEffect(() => {
    if (!leagueId || !profile.master) {
      setRows([])
      return
    }
    cargar(filtroUsuario, filtroCorreo, filtroLiga, filtroEstado).catch((reason: Error) => setError(reason.message))
  }, [leagueId])

  function abrirLigas(row: Usuario) {
    setError(null)
    setAsignacionId(row.id)
    api<LigasUsuario>(`/api/usuarios/${row.id}/ligas`)
      .then((body) => {
        setAsignacion(body)
        setMarcadas(new Set(body.leagues.filter((liga) => liga.asignada).map((liga) => liga.id)))
      })
      .catch((reason: Error) => setError(reason.message))
  }

  function alternarLiga(id: string, marcada: boolean) {
    setMarcadas((previo) => {
      const siguiente = new Set(previo)
      if (marcada) {
        siguiente.add(id)
      } else {
        siguiente.delete(id)
      }
      return siguiente
    })
  }

  async function guardarLigas(event: FormEvent) {
    event.preventDefault()
    if (!asignacion || !asignacionId) {
      return
    }
    setGuardandoLigas(true)
    setError(null)
    try {
      await api<LigasUsuario>(`/api/usuarios/${asignacionId}/ligas`, {
        method: 'PUT',
        body: JSON.stringify({ leagueIds: [...marcadas] }),
      })
      setAsignacion(null)
      setAsignacionId(null)
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudieron guardar las ligas')
    } finally {
      setGuardandoLigas(false)
    }
  }

  function consultar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    cargar().catch((reason: Error) => setError(reason.message))
  }

  async function desactivarSegundoFactor(row: Usuario) {
    if (!window.confirm(`¿Desactivar el segundo factor de ${row.displayName}?`)) {
      return
    }
    setDesactivandoId(row.id)
    setError(null)
    try {
      await api(`/api/usuarios/${row.id}/segundo-factor/desactivar`, { method: 'POST' })
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo desactivar el segundo factor')
    } finally {
      setDesactivandoId(null)
    }
  }

  function reset() {
    setEditing(null)
    setUsername('')
    setEmail('')
    setDisplayName('')
    setPassword('')
    setEstado('ACTIVO')
    setRole('ASISTENTE')
    setFoto(null)
    setFotoTipo(null)
    setQuitarFoto(false)
  }

  function editar(row: Usuario) {
    setEditing(row)
    setUsername(row.username)
    setEmail(row.email ?? '')
    setDisplayName(row.displayName)
    setPassword('')
    setEstado(row.master ? 'ACTIVO' : row.estado)
    setRole(row.role === 'ADMINISTRATIVO' ? 'ADMINISTRATIVO' : 'ASISTENTE')
    setFoto(null)
    setFotoTipo(null)
    setQuitarFoto(false)
    setError(null)
  }

  function onFoto(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    if (!file) return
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
      setFoto(dataUrl)
      setFotoTipo(type)
      setQuitarFoto(false)
      setError(null)
    }
    reader.readAsDataURL(file)
  }

  async function guardar(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const body = {
      leagueId,
      username: username.trim(),
      email: email.trim(),
      displayName: displayName.trim(),
      password: editing?.master ? null : (password.trim() || null),
      estado,
      role: editing?.master ? null : role,
      fotoBase64: foto,
      fotoContentType: fotoTipo,
      clearFoto: quitarFoto,
    }
    try {
      if (editing) {
        await api(`/api/usuarios/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
      } else {
        await api('/api/usuarios', { method: 'POST', body: JSON.stringify(body) })
      }
      reset()
      setFotoStamp((value) => value + 1)
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar el usuario')
    }
  }

  if (!profile.master) {
    return <p>Solo el master administra usuarios.</p>
  }

  return (
    <section className="catalog">
      {!leagueId && <p>Selecciona una liga.</p>}
      {error && <p className="down">{error}</p>}
      {leagueId && (
        <form className="filtros" onSubmit={consultar}>
          <label>
            Usuario
            <input value={filtroUsuario} onChange={(event) => setFiltroUsuario(event.target.value)} />
          </label>
          <label>
            Correo
            <input value={filtroCorreo} onChange={(event) => setFiltroCorreo(event.target.value)} />
          </label>
          <label>
            Liga
            <input value={filtroLiga} onChange={(event) => setFiltroLiga(event.target.value)} />
          </label>
          <label>
            Estado
            <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
              <option value="ACTIVO">Activo</option>
              <option value="INACTIVO">Inactivo</option>
              <option value="BLOQUEADO">Bloqueado</option>
              <option value="">Todos</option>
            </select>
          </label>
          <button type="submit">Consultar</button>
        </form>
      )}
      <table>
        <thead>
          <tr>
            <th>Foto</th>
            <th>Usuario</th>
            <th>Correo</th>
            <th>Nombre</th>
            <th>Rol</th>
            <th>Estado</th>
            <th>Segundo factor</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              <td><FotoUsuario id={row.id} hasFoto={row.hasFoto} stamp={fotoStamp} /></td>
              <td>{row.username}</td>
              <td>{row.email}</td>
              <td>{row.displayName}</td>
              <td>{row.master ? 'Master' : etiquetaRol(row.role)}</td>
              <td>{etiqueta(row.estado)}</td>
              <td className={row.segundoFactorActivo ? 'ok' : undefined}>{etiquetaSegundoFactor(row.segundoFactorActivo)}</td>
              <td className="actions">
                <button type="button" onClick={() => editar(row)}>Editar</button>
                {!row.master && (
                  <button type="button" className="ghost" onClick={() => abrirLigas(row)}>Asignación de ligas</button>
                )}
                {row.segundoFactorActivo && (
                  <button
                    type="button"
                    className="ghost"
                    disabled={desactivandoId === row.id}
                    onClick={() => void desactivarSegundoFactor(row)}
                  >
                    Desactivar segundo factor
                  </button>
                )}
              </td>
            </tr>
          ))}
          {rows.length === 0 && <tr><td colSpan={8}>No hay usuarios.</td></tr>}
        </tbody>
      </table>
      {leagueId && (
        <form ref={formEdicion} onSubmit={guardar}>
          <h2>{editing ? 'Editar usuario' : 'Nuevo usuario'}</h2>
          <label>
            Usuario
            <input value={username} maxLength={80} required disabled={editing != null} onChange={(event) => setUsername(event.target.value)} />
          </label>
          <label>
            Correo
            <input type="email" value={email} maxLength={255} required onChange={(event) => setEmail(event.target.value)} />
          </label>
          <label>
            Nombre
            <input value={displayName} maxLength={160} required onChange={(event) => setDisplayName(event.target.value)} />
          </label>
          {editing?.master !== true && (
            <label>
              Clave
              <input type="password" value={password} autoComplete="new-password" required={editing == null} onChange={(event) => setPassword(event.target.value)} />
            </label>
          )}
          <label>
            Estado
            <select value={estado} disabled={editing?.master === true} onChange={(event) => setEstado(event.target.value)}>
              <option value="ACTIVO">Activo</option>
              <option value="INACTIVO">Inactivo</option>
              <option value="BLOQUEADO">Bloqueado</option>
            </select>
          </label>
          {editing?.master !== true && (
            <label>
              Rol
              <select value={role} required onChange={(event) => setRole(event.target.value)}>
                <option value="ADMINISTRATIVO">Administrativo</option>
                <option value="ASISTENTE">Asistente</option>
              </select>
            </label>
          )}
          <label>
            Foto
            <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={onFoto} />
          </label>
          {editing?.hasFoto && (
            <label className="check">
              <input type="checkbox" checked={quitarFoto} onChange={(event) => setQuitarFoto(event.target.checked)} />
              Quitar foto
            </label>
          )}
          <button type="submit">Guardar</button>
          {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
        </form>
      )}
      {asignacion && (
        <div className="modal-fondo" onClick={() => { setAsignacion(null); setAsignacionId(null) }}>
          <div className="modal" role="dialog" aria-modal="true" aria-labelledby="asignacion-titulo" onClick={(event) => event.stopPropagation()}>
            <h2 id="asignacion-titulo">{asignacion.displayName} — {etiquetaRol(asignacion.role) || 'Sin rol'}</h2>
            {!asignacion.role && <p className="down">Asigna un rol al usuario antes de darle ligas.</p>}
            <form onSubmit={guardarLigas}>
              {asignacion.leagues.map((liga) => (
                <label key={liga.id} className="check">
                  <input
                    type="checkbox"
                    checked={marcadas.has(liga.id)}
                    disabled={!asignacion.role}
                    onChange={(event) => alternarLiga(liga.id, event.target.checked)}
                  />
                  {liga.name}
                </label>
              ))}
              {asignacion.leagues.length === 0 && <p>No hay ligas activas.</p>}
              <button type="submit" disabled={guardandoLigas || !asignacion.role}>Guardar</button>
              <button type="button" className="ghost" onClick={() => { setAsignacion(null); setAsignacionId(null) }}>Cerrar</button>
            </form>
          </div>
        </div>
      )}
    </section>
  )
}
