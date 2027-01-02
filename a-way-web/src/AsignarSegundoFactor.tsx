import { useEffect, useRef, useState, type FormEvent } from 'react'
import { api } from './api'
import { IconoMenu } from './IconoMenu'
import { categoriasDe, funcionalidadesDe } from './funcionalidades'

type Profile = {
  master: boolean
}

type NodoApi = {
  codigo: string
  habilitado: boolean
}

type ItemApi = {
  codigo: string
  opcion: string
  categoria: string
  etiqueta: string
  exigido: boolean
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

const ARBOL_LIGA: Rama[] = [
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
      { codigo: 'menu:general', label: 'General', hijos: [{ id: 'canchas', label: 'Canchas' }, { id: 'arbitros', label: 'Árbitros' }] },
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
  { codigo: 'menu:seguridad', label: 'Seguridad', hijos: [{ id: 'usuarios-liga', label: 'Usuarios de la liga' }, { id: 'segundo-factor', label: 'Segundo factor' }, { id: 'cambio-clave', label: 'Cambio de clave' }] },
  { codigo: 'menu:suscripcion', label: 'Suscripción', hijos: [{ id: 'pago-suscripcion', label: 'Pagos' }] },
]

const ARBOL_MASTER: Rama[] = [
  ...ARBOL_LIGA.slice(0, 7),
  {
    codigo: 'menu:suscripcion-master',
    label: 'Suscripción',
    hijos: [
      { id: 'planes-suscripcion', label: 'Planes' },
      { id: 'validar-suscripciones', label: 'Validar suscripciones' },
      { id: 'reporte-pagos', label: 'Reporte de pagos' },
      { id: 'pago-suscripcion', label: 'Pagos' },
    ],
  },
  {
    codigo: 'menu:seguridad-master',
    label: 'Seguridad',
    hijos: [
      { id: 'usuarios', label: 'Usuario' },
      { id: 'usuarios-liga', label: 'Usuarios de la liga' },
      { id: 'menu-roles', label: 'Menú Roles' },
      { id: 'funcionalidades-roles', label: 'Funcionalidades por rol' },
      { id: 'asignar-segundo-factor', label: 'Asignar Segundo Factor a funcionalidades' },
      { id: 'cambio-clave', label: 'Cambio de clave' },
      { id: 'segundo-factor', label: 'Segundo factor' },
    ],
  },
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

registrarPadres(ARBOL_LIGA)

function esRama(nodo: Hoja | Rama): nodo is Rama {
  return 'codigo' in nodo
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

function filtrarArbol(nodos: Array<Hoja | Rama>, habilitadas: Set<string>): Array<Hoja | Rama> {
  const resultado: Array<Hoja | Rama> = []
  for (const nodo of nodos) {
    if (esRama(nodo)) {
      const hijos = filtrarArbol(nodo.hijos, habilitadas)
      if (hijos.length > 0) {
        resultado.push({ ...nodo, hijos })
      }
    } else if (habilitadas.has(nodo.id)) {
      resultado.push(nodo)
    }
  }
  return resultado
}

function hojas(nodos: Array<Hoja | Rama>): Hoja[] {
  const resultado: Hoja[] = []
  for (const nodo of nodos) {
    if (esRama(nodo)) {
      resultado.push(...hojas(nodo.hijos))
    } else {
      resultado.push(nodo)
    }
  }
  return resultado
}

function hijosVisibles(rama: Rama) {
  if (rama.hijos.length === 1 && !esRama(rama.hijos[0]) && rama.hijos[0].label === rama.label) {
    return rama.hijos
  }
  return rama.hijos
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

export function AsignarSegundoFactorScreen({ profile, leagueId }: { profile: Profile; leagueId: string }) {
  const [rol, setRol] = useState('MASTER')
  const [opciones, setOpciones] = useState<Set<string>>(new Set())
  const [opcion, setOpcion] = useState<string | null>(null)
  const [activas, setActivas] = useState<Set<string>>(new Set())
  const [exigidas, setExigidas] = useState<Set<string>>(new Set())
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)
  const [pidiendoClave, setPidiendoClave] = useState(false)
  const [clave, setClave] = useState('')
  const [errorClave, setErrorClave] = useState<string | null>(null)

  useEffect(() => {
    if (!profile.master) {
      return
    }
    if (rol !== 'MASTER' && !leagueId) {
      return
    }
    let cancelado = false
    setAviso(null)
    setError(null)
    setOpcion(null)
    const consulta = rol === 'MASTER'
      ? api<ItemApi[]>('/api/funcionalidades-segundo-factor?rol=MASTER')
      : Promise.all([
        api<NodoApi[]>(`/api/menu-roles?leagueId=${leagueId}&rol=${rol}`),
        api<ItemApi[]>(`/api/funcionalidades-segundo-factor?leagueId=${leagueId}&rol=${rol}`),
      ])
    consulta
      .then((resultado) => {
        if (cancelado) {
          return
        }
        if (rol === 'MASTER') {
          const items = resultado as ItemApi[]
          setOpciones(new Set(hojas(ARBOL_MASTER).map((hoja) => hoja.id)))
          setActivas(new Set(items.map((item) => item.codigo)))
          setExigidas(new Set(items.filter((item) => item.exigido).map((item) => item.codigo)))
          return
        }
        const [nodos, items] = resultado as [NodoApi[], ItemApi[]]
        const marcas = new Map(nodos.map((nodo) => [nodo.codigo, nodo.habilitado]))
        const siguientes = new Set<string>()
        for (const hoja of hojas(ARBOL_LIGA)) {
          if (efectiva(`opcion:${hoja.id}`, marcas)) {
            siguientes.add(hoja.id)
          }
        }
        setOpciones(siguientes)
        setActivas(new Set(items.map((item) => item.codigo)))
        setExigidas(new Set(items.filter((item) => item.exigido).map((item) => item.codigo)))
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

  function fijar(codigos: string[], marcado: boolean) {
    setExigidas((previo) => {
      const siguiente = new Set(previo)
      for (const codigo of codigos) {
        if (!activas.has(codigo)) {
          continue
        }
        if (marcado) {
          siguiente.add(codigo)
        } else {
          siguiente.delete(codigo)
        }
      }
      return siguiente
    })
    setAviso(null)
  }

  function guardar(event: FormEvent) {
    event.preventDefault()
    if (rol !== 'MASTER' && !leagueId) {
      setError('Selecciona una liga.')
      return
    }
    setError(null)
    setAviso(null)
    setClave('')
    setErrorClave(null)
    setPidiendoClave(true)
  }

  async function confirmarClave(event: FormEvent) {
    event.preventDefault()
    if (!clave) {
      setErrorClave('La clave es obligatoria')
      return
    }
    setErrorClave(null)
    setGuardando(true)
    try {
      const items = await api<ItemApi[]>('/api/funcionalidades-segundo-factor', {
        method: 'PUT',
        body: JSON.stringify({ leagueId: rol === 'MASTER' ? null : leagueId, rol, exigidos: [...exigidas], clave }),
      })
      setExigidas(new Set(items.filter((item) => item.exigido).map((item) => item.codigo)))
      setClave('')
      setPidiendoClave(false)
      setAviso('Segundo factor guardado')
    } catch (reason) {
      setErrorClave(reason instanceof Error ? reason.message : 'No se pudo guardar el segundo factor')
    } finally {
      setGuardando(false)
    }
  }

  function cancelarClave() {
    if (guardando) {
      return
    }
    setClave('')
    setErrorClave(null)
    setPidiendoClave(false)
  }

  if (!profile.master) {
    return <p>Solo el master asigna el segundo factor a las funcionalidades.</p>
  }

  if (rol !== 'MASTER' && !leagueId) {
    return <p>Selecciona una liga.</p>
  }

  const arbol = filtrarArbol(rol === 'MASTER' ? ARBOL_MASTER : ARBOL_LIGA, opciones) as Rama[]
  const catalogo = opcion ? funcionalidadesDe(opcion).filter((item) => activas.has(item.codigo)) : []
  const categorias = opcion ? categoriasDe(opcion).filter((categoria) => catalogo.some((item) => item.categoria === categoria)) : []

  return (
    <section className="catalog funcionalidades-roles">
      {error && <p className="down">{error}</p>}
      {aviso && <p>{aviso}</p>}
      <form onSubmit={guardar}>
        <label>
          Rol
          <select value={rol} onChange={(event) => setRol(event.target.value)}>
            <option value="MASTER">Master</option>
            <option value="ADMINISTRATIVO">Administrativo</option>
            <option value="ASISTENTE">Asistente</option>
          </select>
        </label>
        <div className="funcionalidades-paneles">
          <ul className="arbol-menu">
            {arbol.map((rama) => (
              <RamaNodo key={rama.codigo} rama={rama} opcion={opcion} onElegir={setOpcion} />
            ))}
          </ul>
          <div className="funcionalidades-detalle">
            {!opcion && <p>Selecciona una opción del menú.</p>}
            {opcion && catalogo.length === 0 && <p>Esta opción no tiene funcionalidades activas.</p>}
            {opcion && catalogo.length > 0 && (
              <ul className="arbol-menu">
                {categorias.map((categoria) => {
                  const items = catalogo.filter((item) => item.categoria === categoria)
                  const marcadas = items.filter((item) => exigidas.has(item.codigo)).length
                  return (
                    <CategoriaNodo
                      key={categoria}
                      categoria={categoria}
                      items={items}
                      exigidas={exigidas}
                      completo={marcadas === items.length}
                      parcial={marcadas > 0 && marcadas < items.length}
                      onFijar={fijar}
                    />
                  )
                })}
              </ul>
            )}
          </div>
        </div>
        <button type="submit" disabled={guardando}>Guardar</button>
      </form>
      {pidiendoClave && (
        <div className="modal-fondo" role="presentation">
          <form className="modal" role="dialog" aria-modal="true" aria-labelledby="clave-segundo-factor-titulo" onSubmit={confirmarClave}>
            <h2 id="clave-segundo-factor-titulo">Confirmar clave</h2>
            <p>Ingresa tu clave para guardar el cambio.</p>
            <label>
              Clave
              <input type="password" value={clave} autoFocus autoComplete="current-password" onChange={(event) => setClave(event.target.value)} />
            </label>
            {errorClave && <p className="down">{errorClave}</p>}
            <div className="actions">
              <button type="submit" disabled={guardando || clave === ''}>Continuar</button>
              <button type="button" className="ghost" disabled={guardando} onClick={cancelarClave}>Cancelar</button>
            </div>
          </form>
        </div>
      )}
    </section>
  )
}

function RamaNodo({ rama, opcion, onElegir }: { rama: Rama; opcion: string | null; onElegir: (id: string) => void }) {
  const [abierto, setAbierto] = useState(true)
  const visibles = hijosVisibles(rama)
  const hojaUnica = rama.hijos.length === 1 && !esRama(rama.hijos[0]) && rama.hijos[0].label === rama.label
    ? rama.hijos[0]
    : null
  return (
    <li className={abierto ? 'arbol-nodo is-open' : 'arbol-nodo'}>
      <div className="arbol-fila">
        {hojaUnica ? (
          <button type="button" className={opcion === hojaUnica.id ? 'arbol-nombre is-selected' : 'arbol-nombre'} onClick={() => onElegir(hojaUnica.id)}>
            <IconoMenu nombre={rama.label} />
            {rama.label}
          </button>
        ) : visibles.length > 0 ? (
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
      {!hojaUnica && visibles.length > 0 && (
        <ul>
          {visibles.map((hijo) => esRama(hijo) ? (
            <RamaNodo key={hijo.codigo} rama={hijo} opcion={opcion} onElegir={onElegir} />
          ) : (
            <li key={hijo.id}>
              <div className="arbol-fila">
                <button type="button" className={opcion === hijo.id ? 'arbol-nombre is-selected' : 'arbol-nombre'} onClick={() => onElegir(hijo.id)}>
                  <IconoMenu nombre={hijo.label} />
                  {hijo.label}
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}
    </li>
  )
}

function CategoriaNodo({
  categoria,
  items,
  exigidas,
  completo,
  parcial,
  onFijar,
}: {
  categoria: string
  items: { codigo: string; etiqueta: string }[]
  exigidas: Set<string>
  completo: boolean
  parcial: boolean
  onFijar: (codigos: string[], marcado: boolean) => void
}) {
  const [abierto, setAbierto] = useState(true)
  return (
    <li className={abierto ? 'arbol-nodo is-open' : 'arbol-nodo'}>
      <div className="arbol-fila">
        <Check completo={completo} parcial={parcial} onChange={(marcado) => onFijar(items.map((item) => item.codigo), marcado)} />
        <button type="button" className="arbol-nombre" aria-expanded={abierto} onClick={() => setAbierto((valor) => !valor)}>
          {categoria}
        </button>
      </div>
      <ul>
        {items.map((item) => (
          <li key={item.codigo}>
            <div className="arbol-fila">
              <Check completo={exigidas.has(item.codigo)} parcial={false} onChange={(marcado) => onFijar([item.codigo], marcado)} />
              <span className="arbol-nombre">{item.etiqueta}</span>
            </div>
          </li>
        ))}
      </ul>
    </li>
  )
}
