import { useEffect, useRef, useState, type FormEvent } from 'react'
import { api } from './api'
import { IconoMenu } from './IconoMenu'

type Profile = {
  master: boolean
}

type NodoApi = {
  codigo: string
  tipo: string
  habilitado: boolean
}

type Hoja = {
  id: string
  label: string
}

type Rama = {
  codigo: string
  label: string
  hijos: Array<Hoja | Rama>
}

const ARBOL: Rama[] = [
  { codigo: 'menu:inicio', label: 'Inicio', hijos: [{ id: 'inicio', label: 'Inicio' }] },
  {
    codigo: 'menu:competencia',
    label: 'Competencia',
    hijos: [
      { id: 'ligas', label: 'Ligas' },
      { id: 'ediciones', label: 'Ediciones' },
      { id: 'categorias', label: 'Categorías' },
    ],
  },
  {
    codigo: 'menu:inscripcion',
    label: 'Inscripción',
    hijos: [
      { id: 'inscripciones', label: 'Inscripción equipo' },
      { id: 'refuerzos', label: 'Inscripción refuerzo' },
    ],
  },
  {
    codigo: 'menu:club',
    label: 'Club',
    hijos: [
      { id: 'equipos', label: 'Equipos' },
      { id: 'jugadores', label: 'Jugadores' },
    ],
  },
  {
    codigo: 'menu:fixture',
    label: 'Fixture',
    hijos: [
      { id: 'grupos', label: 'Grupos' },
      { id: 'fases', label: 'Fases' },
      { id: 'clasificacion', label: 'Clasificación' },
      { id: 'calendario', label: 'Calendario' },
      { id: 'horarios', label: 'Horarios' },
    ],
  },
  {
    codigo: 'menu:jornada',
    label: 'Jornada',
    hijos: [
      { id: 'resultados', label: 'Resultados' },
      { id: 'goles', label: 'Goleadores' },
      { id: 'tabla', label: 'Tabla' },
      { id: 'suspensiones-jugador', label: 'Suspender jugador' },
      { id: 'sanciones-equipo', label: 'Sanciones a equipos' },
    ],
  },
  {
    codigo: 'menu:administracion',
    label: 'Administración',
    hijos: [
      {
        codigo: 'menu:general',
        label: 'General',
        hijos: [
          { id: 'canchas', label: 'Canchas' },
          { id: 'arbitros', label: 'Árbitros' },
        ],
      },
      {
        codigo: 'menu:disciplina',
        label: 'Disciplina',
        hijos: [
          { id: 'sanciones-jugador', label: 'Multas económicas' },
          { id: 'catalogo-tarjetas', label: 'Tarjetas' },
          { id: 'suspensiones', label: 'Suspensiones' },
        ],
      },
      {
        codigo: 'menu:criterio-desempate',
        label: 'Criterio de desempate',
        hijos: [
          { id: 'desempate-goleadores', label: 'Desempate goleadores' },
          { id: 'desempate-equipos', label: 'Desempate equipos' },
        ],
      },
      {
        codigo: 'menu:publicaciones',
        label: 'Publicaciones',
        hijos: [
          { id: 'publicaciones', label: 'Gráficos' },
          { id: 'tiktok-videos', label: 'Videos TikTok' },
        ],
      },
    ],
  },
  { codigo: 'menu:seguridad', label: 'Seguridad', hijos: [{ id: 'segundo-factor', label: 'Segundo factor' }, { id: 'cambio-clave', label: 'Cambio de clave' }] },
  { codigo: 'menu:suscripcion', label: 'Suscripción', hijos: [{ id: 'pago-suscripcion', label: 'Nuevo pago' }] },
]

const PADRES: Record<string, string | undefined> = {}

function registrarPadres(nodos: Array<Hoja | Rama>, padre?: string) {
  for (const nodo of nodos) {
    if ('codigo' in nodo) {
      PADRES[nodo.codigo] = padre
      registrarPadres(nodo.hijos, nodo.codigo)
    } else if (padre) {
      PADRES[`opcion:${nodo.id}`] = padre
    }
  }
}

registrarPadres(ARBOL)

function esRama(nodo: Hoja | Rama): nodo is Rama {
  return 'codigo' in nodo
}

function opcionesDe(nodo: Hoja | Rama): string[] {
  if (!esRama(nodo)) {
    return [nodo.id]
  }
  return nodo.hijos.flatMap(opcionesDe)
}

function efectiva(codigo: string, marcas: Map<string, boolean>) {
  let actual: string | undefined = codigo
  while (actual) {
    if (marcas.get(actual) === false) {
      return false
    }
    actual = PADRES[actual]
  }
  return true
}

function Check({ completo, parcial, onChange }: { completo: boolean; parcial: boolean; onChange: (marcado: boolean) => void }) {
  const ref = useRef<HTMLInputElement>(null)
  useEffect(() => {
    if (ref.current) {
      ref.current.indeterminate = parcial
    }
  }, [parcial])
  return (
    <input
      ref={ref}
      className="arbol-check"
      type="checkbox"
      checked={completo}
      onChange={(event) => onChange(event.target.checked)}
    />
  )
}

function hijosVisibles(rama: Rama) {
  if (rama.hijos.length === 1 && !esRama(rama.hijos[0]) && rama.hijos[0].label === rama.label) {
    return []
  }
  return rama.hijos
}

export function MenuRolesScreen({ profile, leagueId }: { profile: Profile; leagueId: string }) {
  const [rol, setRol] = useState('ADMINISTRATIVO')
  const [activas, setActivas] = useState<Set<string>>(new Set())
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)

  useEffect(() => {
    if (!profile.master || !leagueId) {
      return
    }
    let cancelado = false
    setAviso(null)
    setError(null)
    api<NodoApi[]>(`/api/menu-roles?leagueId=${leagueId}&rol=${rol}`)
      .then((nodos) => {
        if (cancelado) {
          return
        }
        const marcas = new Map(nodos.map((nodo) => [nodo.codigo, nodo.habilitado]))
        const siguientes = new Set<string>()
        for (const rama of ARBOL) {
          for (const id of opcionesDe(rama)) {
            if (efectiva(`opcion:${id}`, marcas)) {
              siguientes.add(id)
            }
          }
        }
        setActivas(siguientes)
      })
      .catch((reason: Error) => {
        if (!cancelado) {
          setError(reason.message)
        }
      })
    return () => {
      cancelado = true
    }
  }, [rol, profile.master, leagueId])

  function fijar(ids: string[], marcado: boolean) {
    setActivas((previo) => {
      const siguiente = new Set(previo)
      for (const id of ids) {
        if (marcado) {
          siguiente.add(id)
        } else {
          siguiente.delete(id)
        }
      }
      return siguiente
    })
    setAviso(null)
  }

  async function guardar(event: FormEvent) {
    event.preventDefault()
    if (!leagueId) {
      setError('Selecciona una liga.')
      return
    }
    setError(null)
    setAviso(null)
    setGuardando(true)
    const habilitados: string[] = []
    for (const codigo of Object.keys(PADRES)) {
      if (codigo.startsWith('menu:') && opcionesDeCodigo(codigo).some((id) => activas.has(id))) {
        habilitados.push(codigo)
      }
    }
    for (const id of activas) {
      habilitados.push(`opcion:${id}`)
    }
    try {
      await api<NodoApi[]>('/api/menu-roles', { method: 'PUT', body: JSON.stringify({ leagueId, rol, habilitados }) })
      setAviso('Menú guardado')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar el menú')
    } finally {
      setGuardando(false)
    }
  }

  if (!profile.master) {
    return <p>Solo el master administra el menú de roles.</p>
  }

  if (!leagueId) {
    return <p>Selecciona una liga.</p>
  }

  return (
    <section className="catalog">
      {error && <p className="down">{error}</p>}
      {aviso && <p>{aviso}</p>}
      <form onSubmit={guardar}>
        <label>
          Rol
          <select value={rol} onChange={(event) => setRol(event.target.value)}>
            <option value="ADMINISTRATIVO">Administrativo</option>
            <option value="ASISTENTE">Asistente</option>
          </select>
        </label>
        <ul className="arbol-menu">
          {ARBOL.map((rama) => (
            <RamaNodo key={rama.codigo} rama={rama} activas={activas} onFijar={fijar} />
          ))}
        </ul>
        <button type="submit" disabled={guardando}>Guardar</button>
      </form>
    </section>
  )
}

function opcionesDeCodigo(codigo: string) {
  const rama = buscarRama(ARBOL, codigo)
  return rama ? opcionesDe(rama) : []
}

function buscarRama(nodos: Array<Hoja | Rama>, codigo: string): Rama | null {
  for (const nodo of nodos) {
    if (!esRama(nodo)) {
      continue
    }
    if (nodo.codigo === codigo) {
      return nodo
    }
    const hallada = buscarRama(nodo.hijos, codigo)
    if (hallada) {
      return hallada
    }
  }
  return null
}

function RamaNodo({ rama, activas, onFijar }: { rama: Rama; activas: Set<string>; onFijar: (ids: string[], marcado: boolean) => void }) {
  const [abierto, setAbierto] = useState(false)
  const ids = opcionesDe(rama)
  const visibles = hijosVisibles(rama)
  const marcadas = ids.filter((id) => activas.has(id)).length
  const completo = ids.length > 0 && marcadas === ids.length
  const parcial = marcadas > 0 && marcadas < ids.length
  return (
    <li className={abierto ? 'arbol-nodo is-open' : 'arbol-nodo'}>
      <div className="arbol-fila">
        <Check completo={completo} parcial={parcial} onChange={(marcado) => onFijar(ids, marcado)} />
        {visibles.length > 0 ? (
          <button type="button" className="arbol-nombre" aria-expanded={abierto} onClick={() => setAbierto((valor) => !valor)}>
            <IconoMenu nombre={rama.label} />
            {rama.label}
          </button>
        ) : (
          <span className="arbol-nombre">
            <IconoMenu nombre={rama.label} />
            {rama.label}
          </span>
        )}
      </div>
      {visibles.length > 0 && (
        <ul>
          {visibles.map((hijo) => esRama(hijo) ? (
            <RamaNodo key={hijo.codigo} rama={hijo} activas={activas} onFijar={onFijar} />
          ) : (
            <li key={hijo.id}>
              <div className="arbol-fila">
                <Check completo={activas.has(hijo.id)} parcial={false} onChange={(marcado) => onFijar([hijo.id], marcado)} />
                <span className="arbol-nombre">
                  <IconoMenu nombre={hijo.label} />
                  {hijo.label}
                </span>
              </div>
            </li>
          ))}
        </ul>
      )}
    </li>
  )
}
