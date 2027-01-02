import { useEffect, useState, type FormEvent } from 'react'
import { api } from './api'
import { puedeFuncionalidad } from './funcionalidades'

type Pendiente = {
  id: string
  correo: string
  fechaVenceToken: string
}

type UsuarioLiga = {
  id: string
  username: string
  email: string
  displayName: string
  role: string
  estado: string
}

type Lista = {
  pendientes: Pendiente[]
  usuarios: UsuarioLiga[]
}

function etiquetaRol(rol: string) {
  if (rol === 'ADMINISTRATIVO') return 'Administrativo'
  if (rol === 'ASISTENTE') return 'Asistente'
  return rol
}

function etiquetaEstado(estado: string) {
  if (estado === 'INACTIVO') return 'Inactivo'
  if (estado === 'BLOQUEADO') return 'Bloqueado'
  return 'Activo'
}

function fecha(valor: string) {
  const fechaValor = new Date(valor)
  if (Number.isNaN(fechaValor.getTime())) return valor
  return fechaValor.toLocaleString('es-EC')
}

export function UsuariosLigaScreen({ leagueId }: { leagueId: string }) {
  const [correo, setCorreo] = useState('')
  const [lista, setLista] = useState<Lista>({ pendientes: [], usuarios: [] })
  const [error, setError] = useState<string | null>(null)
  const [mensaje, setMensaje] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)

  async function cargar() {
    const siguiente = await api<Lista>('/api/usuarios-liga')
    setLista({
      pendientes: siguiente.pendientes ?? [],
      usuarios: siguiente.usuarios ?? [],
    })
  }

  useEffect(() => {
    setError(null)
    setMensaje(null)
    void cargar().catch((reason) => {
      setError(reason instanceof Error ? reason.message : 'No se pudo consultar los usuarios de la liga')
    })
  }, [leagueId])

  async function guardar(event: FormEvent) {
    event.preventDefault()
    setEnviando(true)
    setError(null)
    setMensaje(null)
    try {
      const resultado = await api<{ mensaje: string }>('/api/usuarios-liga', {
        method: 'POST',
        body: JSON.stringify({ correo: correo.trim() }),
      })
      setCorreo('')
      setMensaje(resultado.mensaje)
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar el correo')
    } finally {
      setEnviando(false)
    }
  }

  async function eliminar(id: string) {
    setEnviando(true)
    setError(null)
    setMensaje(null)
    try {
      const resultado = await api<{ mensaje: string }>(`/api/usuarios-liga/${id}/eliminar`, { method: 'POST' })
      setMensaje(resultado.mensaje)
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo eliminar la invitación')
    } finally {
      setEnviando(false)
    }
  }

  async function reenviar(id: string) {
    setEnviando(true)
    setError(null)
    setMensaje(null)
    try {
      const resultado = await api<{ mensaje: string }>(`/api/usuarios-liga/${id}/reenviar`, { method: 'POST' })
      setMensaje(resultado.mensaje)
      await cargar()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo reenviar el token')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <section className="catalog">
      {!leagueId && <p>Selecciona una liga.</p>}
      {error && <p className="down">{error}</p>}
      {mensaje && <p className="ok">{mensaje}</p>}
      {leagueId && puedeFuncionalidad('usuarios-liga:guardar') && (
        <form className="filtros" onSubmit={guardar}>
          <label>
            Correo
            <input
              type="email"
              value={correo}
              onChange={(event) => setCorreo(event.target.value)}
            />
          </label>
          <button type="submit" disabled={enviando || correo.trim() === ''}>
            Guardar
          </button>
        </form>
      )}
      <h2>Invitaciones pendientes</h2>
      <table>
        <thead>
          <tr>
            <th>Correo</th>
            <th>Vence</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          {lista.pendientes.length === 0 && (
            <tr>
              <td colSpan={3}>No hay invitaciones pendientes.</td>
            </tr>
          )}
          {lista.pendientes.map((item) => (
            <tr key={item.id}>
              <td>{item.correo}</td>
              <td>{fecha(item.fechaVenceToken)}</td>
              <td className="actions">
                {puedeFuncionalidad('usuarios-liga:reenviar') && (
                  <button type="button" disabled={enviando} onClick={() => { void reenviar(item.id) }}>
                    Reenviar token
                  </button>
                )}
                {puedeFuncionalidad('usuarios-liga:eliminar') && (
                  <button type="button" className="ghost" disabled={enviando} onClick={() => { void eliminar(item.id) }}>
                    Eliminar invitación
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <h2>Usuarios asociados</h2>
      <table>
        <thead>
          <tr>
            <th>Usuario</th>
            <th>Correo</th>
            <th>Nombre</th>
            <th>Rol</th>
            <th>Estado</th>
          </tr>
        </thead>
        <tbody>
          {lista.usuarios.length === 0 && (
            <tr>
              <td colSpan={5}>No hay usuarios asociados.</td>
            </tr>
          )}
          {lista.usuarios.map((item) => (
            <tr key={item.id}>
              <td>{item.username}</td>
              <td>{item.email}</td>
              <td>{item.displayName}</td>
              <td>{etiquetaRol(item.role)}</td>
              <td>{etiquetaEstado(item.estado)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  )
}
