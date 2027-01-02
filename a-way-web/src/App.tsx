import { useEffect, useRef, useState, type ChangeEvent } from 'react'
import logoSistema from './assets/logo-sistema.png'
import './App.css'
import { api, fijarLigaSeleccionada } from './api'
import { fijarFuncionalidades, puedeFuncionalidad } from './funcionalidades'
import { FuncionalidadesRolesScreen } from './FuncionalidadesRoles'
import { AsignarSegundoFactorScreen } from './AsignarSegundoFactor'
import { DialogoSegundoFactor } from './DialogoSegundoFactor'
import { ArbitrosScreen } from './Arbitros'
import { CategoryScreen, EditionScreen, LeagueScreen, PlayerScreen, TeamScreen } from './Catalog'
import { CalendarioScreen } from './Calendario'
import { ClasificacionScreen } from './Clasificacion'
import { CanchasScreen } from './Canchas'
import { FasesScreen } from './Fases'
import { GruposScreen } from './Grupos'
import { HorariosScreen } from './Horarios'
import { ResultadosScreen } from './Resultados'
import { GoleadoresScreen } from './Goleadores'
import { TablaScreen } from './Tabla'
import { InscripcionScreen } from './Inscripciones'
import { RefuerzoScreen } from './Refuerzos'
import { SancionesJugadorScreen } from './SancionesJugador'
import { SuspensionesScreen } from './Suspensiones'
import { SuspensionesJugadorScreen } from './SuspensionesJugador'
import { SancionesEquipoScreen } from './SancionesEquipo'
import { TarjetasCatalogoScreen } from './TarjetasCatalogo'
import { LogoLiga } from './catalogoComun'
import { DesempateGoleadoresScreen } from './DesempateGoleadores'
import { DesempateEquiposScreen } from './DesempateEquipos'
import { PublicacionesScreen } from './Publicaciones'
import { TikTokVideosScreen } from './TikTokVideos'
import { CambioClaveScreen } from './CambioClave'
import { SegundoFactorScreen } from './SegundoFactor'
import { IconoMenu } from './IconoMenu'
import { MenuRolesScreen } from './MenuRoles'
import { UsuariosScreen } from './Usuarios'
import { UsuariosLigaScreen } from './UsuariosLiga'
import { PlanesSuscripcionScreen } from './PlanesSuscripcion'
import { ValidarSuscripcionesScreen } from './ValidarSuscripciones'
import { AlertaPagos } from './AlertaPagos'
import { PagoSuscripcionScreen } from './PagoSuscripcion'
import { ReportePagosScreen } from './ReportePagos'
import { LoginScreen } from './Login'
import { accesosUsados, menuGroups, opcionMaster, sections, sumarUso, type SectionId } from './menuApp'
import { AppFooter } from './AppFooter'

type Membership = {
  leagueId: string
  leagueName: string
  role: string
}

type Profile = {
  username: string
  displayName: string
  master: boolean
  hasFoto?: boolean
  sessionTimeoutMinutes?: number
  memberships: Membership[]
  opciones?: string[]
  funcionalidades?: string[]
  claveTemporal?: boolean
  tieneLigaVigente?: boolean
}

const apiBase = import.meta.env.VITE_API_BASE_URL ?? ''

function FotoSesion({ hasFoto, onActualizada }: { hasFoto?: boolean; onActualizada: (profile: Profile) => void }) {
  const [falla, setFalla] = useState(false)
  const [abierta, setAbierta] = useState(false)
  const [marca, setMarca] = useState(0)
  const [error, setError] = useState<string | null>(null)
  const caja = useRef<HTMLSpanElement>(null)
  const archivo = useRef<HTMLInputElement>(null)

  useEffect(() => {
    setFalla(false)
  }, [hasFoto])

  useEffect(() => {
    if (!abierta) return
    function cerrar(event: MouseEvent) {
      if (!caja.current?.contains(event.target as Node)) {
        setAbierta(false)
      }
    }
    document.addEventListener('mousedown', cerrar)
    return () => document.removeEventListener('mousedown', cerrar)
  }, [abierta])

  async function onFoto(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (file.size > 1_500_000) {
      setError('La foto debe pesar menos de 1.5 MB')
      setAbierta(true)
      return
    }
    const dataUrl = await new Promise<string>((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '')
      reader.onerror = () => reject(new Error('La foto no se pudo leer'))
      reader.readAsDataURL(file)
    })
    const declared = (file.type || dataUrl.slice(5, dataUrl.indexOf(';')) || '').toLowerCase()
    const type = declared === 'image/jpg' || declared === 'image/pjpeg' ? 'image/jpeg' : declared
    try {
      onActualizada(await api<Profile>('/api/auth/foto', {
        method: 'POST',
        body: JSON.stringify({ fotoBase64: dataUrl, fotoContentType: type }),
      }))
      setFalla(false)
      setMarca((value) => value + 1)
      setError(null)
      setAbierta(false)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar la foto')
      setAbierta(true)
    }
  }

  return (
    <span className={abierta ? 'session-foto-caja abierta' : 'session-foto-caja'} ref={caja}>
      <button
        type="button"
        className="session-foto-boton"
        aria-label="Foto de usuario"
        aria-expanded={abierta}
        onClick={() => setAbierta((value) => !value)}
      >
        <img
          className="session-foto"
          alt=""
          src={!hasFoto || falla ? '/foto-usuario-default.svg' : `/api/auth/foto?v=${marca}`}
          onError={() => {
            if (!falla) setFalla(true)
          }}
        />
      </button>
      {abierta && (
        <span className="session-foto-opciones">
          {puedeFuncionalidad('inicio:cambiar-foto') && (
            <button type="button" onClick={() => archivo.current?.click()}>Cambiar foto</button>
          )}
          {error && <span className="session-foto-error">{error}</span>}
        </span>
      )}
      <input
        ref={archivo}
        type="file"
        accept="image/jpeg,image/png,image/webp,image/gif"
        hidden
        onChange={(event) => { void onFoto(event) }}
      />
    </span>
  )
}


function reloj(ahora: Date) {
  return ahora.toLocaleString('es-EC', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  })
}

function App() {
  const [profile, setProfile] = useState<Profile | null>(null)
  const [checkingSession, setCheckingSession] = useState(true)
  const [section, setSection] = useState<SectionId>('inicio')
  const [equipoJugadores, setEquipoJugadores] = useState<{ categoryId: string; teamId: string } | null>(null)
  const [openMenu, setOpenMenu] = useState<string | null>(null)
  const [openSubmenu, setOpenSubmenu] = useState<string | null>(null)
  const [leagues, setLeagues] = useState<{ id: string; name: string; hasLogo: boolean; active: boolean }[]>([])
  const [editions, setEditions] = useState<{ id: string; name: string }[]>([])
  const [leagueId, setLeagueId] = useState('')
  const [editionId, setEditionId] = useState('')
  const [scopeVersion, setScopeVersion] = useState(0)
  const [ahora, setAhora] = useState(() => new Date())
  const [ligaOpciones, setLigaOpciones] = useState('')
  const [pagoVencido, setPagoVencido] = useState(false)
  const [suscripcionAlerta, setSuscripcionAlerta] = useState('')
  const [alertaVersion, setAlertaVersion] = useState(0)
  function mostrarInicio() {
    setSection('inicio')
    setSuscripcionAlerta('')
    setEquipoJugadores(null)
    setOpenMenu(null)
    setOpenSubmenu(null)
  }

  function abrirSeccion(id: SectionId, equipo?: { categoryId: string; teamId: string }) {
    if (id === 'jugadores') {
      setEquipoJugadores(equipo ?? null)
    }
    if (id !== 'inicio' && profile) {
      sumarUso(profile.username, id)
    }
    setSection(id)
    setOpenMenu(null)
    setOpenSubmenu(null)
  }

  function refreshScope(next?: { leagueId?: string; editionId?: string }) {
    if (next?.leagueId) {
      setLeagueId(next.leagueId)
    }
    if (next?.editionId) {
      setEditionId(next.editionId)
    }
    setScopeVersion((value) => value + 1)
  }

  useEffect(() => {
    let cancelled = false
    fetch(`${apiBase}/api/auth/me`, { credentials: 'include' })
      .then(async (response) => {
        if (!response.ok) {
          return null
        }
        return (await response.json()) as Profile
      })
      .then((body) => {
        if (!cancelled) {
          setProfile(body)
          setCheckingSession(false)
        }
      })
      .catch(() => {
        if (!cancelled) {
          setCheckingSession(false)
        }
      })
    return () => {
      cancelled = true
    }
  }, [])

  useEffect(() => {
    if (!profile || profile.claveTemporal || (!profile.master && profile.tieneLigaVigente === false)) {
      return
    }
    let cancelled = false
    api<{ id: string; name: string; hasLogo: boolean; active: boolean }[]>('/api/leagues')
      .then((items) => {
        if (cancelled) {
          return
        }
        const activas = items.filter((item) => item.active)
        setLeagues(activas)
        setLeagueId((current) => {
          const visible = (id: string) => activas.some((item) => item.id === id)
          if (current && visible(current)) {
            return current
          }
          return activas[0]?.id ?? ''
        })
      })
      .catch(() => {
        if (!cancelled) {
          setLeagues([])
        }
      })
    return () => {
      cancelled = true
    }
  }, [profile, scopeVersion])

  useEffect(() => {
    if (!leagueId) {
      setEditions([])
      setEditionId('')
      return
    }
    let cancelled = false
    api<{ id: string; name: string }[]>(`/api/editions?leagueId=${leagueId}`)
      .then((items) => {
        if (cancelled) {
          return
        }
        setEditions(items)
        setEditionId((current) => (current && items.some((item) => item.id === current) ? current : items[0]?.id ?? ''))
      })
      .catch(() => {
        if (!cancelled) {
          setEditions([])
          setEditionId('')
        }
      })
    return () => {
      cancelled = true
    }
  }, [leagueId, scopeVersion])

  useEffect(() => {
    fijarLigaSeleccionada(leagueId)
  }, [leagueId])

  useEffect(() => {
    if (!profile || profile.claveTemporal || (!profile.master && profile.tieneLigaVigente === false && !pagoVencido) || !leagueId) {
      return
    }
    if (profile.master) {
      fijarFuncionalidades(true)
      setLigaOpciones(leagueId)
      void api<string[]>('/api/funcionalidades-segundo-factor/mias').catch(() => undefined)
      return
    }
    let cancelled = false
    Promise.all([
      api<string[]>(`/api/menu-roles/opciones?leagueId=${leagueId}`),
      api<string[]>(`/api/funcionalidades-roles/mias?leagueId=${leagueId}`),
      api<string[]>(`/api/funcionalidades-segundo-factor/mias?leagueId=${leagueId}`),
    ])
      .then(([opciones, funcionalidades]) => {
        if (cancelled) {
          return
        }
        fijarFuncionalidades(false, funcionalidades)
        setProfile((actual) => (actual ? { ...actual, opciones, funcionalidades } : actual))
        setLigaOpciones(leagueId)
      })
      .catch(() => {
        if (!cancelled) {
          fijarFuncionalidades(false, [])
          setProfile((actual) => (actual ? { ...actual, opciones: [], funcionalidades: [] } : actual))
          setLigaOpciones(leagueId)
        }
      })
    return () => {
      cancelled = true
    }
  }, [leagueId, profile?.username, profile?.master, pagoVencido])

  useEffect(() => {
    if (!profile || profile.master || !leagueId || ligaOpciones !== leagueId || section === 'inicio') {
      return
    }
    if (opcionMaster(section)) {
      return
    }
    if (!(profile.opciones ?? []).includes(section)) {
      setSection('inicio')
    }
  }, [profile, leagueId, ligaOpciones, section])

  async function onClaveCambiada() {
    const response = await fetch(`${apiBase}/api/auth/me`, { credentials: 'include' })
    if (!response.ok) {
      setProfile(null)
      return
    }
    setProfile((await response.json()) as Profile)
  }

  useEffect(() => {
    const relojId = window.setInterval(() => setAhora(new Date()), 1000)
    return () => window.clearInterval(relojId)
  }, [])

  useEffect(() => {
    if (!profile) return
    const minutos = profile.sessionTimeoutMinutes && profile.sessionTimeoutMinutes > 0
      ? profile.sessionTimeoutMinutes
      : 45
    const limite = minutos * 60 * 1000
    let timer = window.setTimeout(expirar, limite)
    function reiniciar() {
      window.clearTimeout(timer)
      timer = window.setTimeout(expirar, limite)
    }
    async function expirar() {
      await fetch(`${apiBase}/api/auth/logout`, { method: 'POST', credentials: 'include' })
      mostrarInicio()
      setProfile(null)
    }
    const eventos = ['pointerdown', 'keydown', 'mousemove', 'scroll', 'touchstart'] as const
    eventos.forEach((evento) => window.addEventListener(evento, reiniciar, { passive: true }))
    window.addEventListener('away-actividad', reiniciar)
    window.addEventListener('away-sesion-expirada', expirar)
    return () => {
      window.clearTimeout(timer)
      eventos.forEach((evento) => window.removeEventListener(evento, reiniciar))
      window.removeEventListener('away-actividad', reiniciar)
      window.removeEventListener('away-sesion-expirada', expirar)
    }
  }, [profile])

  async function onLogout() {
    await fetch(`${apiBase}/api/auth/logout`, { method: 'POST', credentials: 'include' })
    fijarFuncionalidades(false, [])
    setPagoVencido(false)
    mostrarInicio()
    setProfile(null)
  }

  useEffect(() => {
    if (!profile || profile.claveTemporal || profile.master || profile.tieneLigaVigente !== false || pagoVencido) {
      return
    }
    const timer = window.setTimeout(() => {
      void fetch(`${apiBase}/api/auth/logout`, { method: 'POST', credentials: 'include' })
      fijarFuncionalidades(false, [])
      mostrarInicio()
      setProfile(null)
    }, 5000)
    return () => window.clearTimeout(timer)
  }, [profile, pagoVencido])

  if (checkingSession) {
    return (
      <div className="login-screen">
        <div className="login-cuerpo">
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          <p>Comprobando la sesión…</p>
        </main>
        </div>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  if (!profile) {
    return (
      <LoginScreen
        onIngreso={(siguiente) => {
          mostrarInicio()
          setPagoVencido(false)
          setProfile(siguiente as Profile)
        }}
      />
    )
  }

  if (profile.claveTemporal) {
    return (
      <div className="login-screen">
        <div className="login-cuerpo">
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          <CambioClaveScreen obligatorio onCambiada={onClaveCambiada} />
          <button type="button" className="ghost" onClick={onLogout}>Salir</button>
        </main>
        </div>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  if (!profile.master && profile.tieneLigaVigente === false) {
    const administrativo = profile.memberships.some((item) => item.role === 'ADMINISTRATIVO')
    if (administrativo && pagoVencido) {
      return (
        <div className="login-screen pago-vencido">
          <div className="login-cuerpo">
          <main>
            <div className="login-logo">
              <img src={logoSistema} alt="A-WAY" />
            </div>
            <h1>Pagos</h1>
            <PagoSuscripcionScreen onSalir={() => void onLogout()} />
          </main>
          </div>
          <AppFooter className="login-pie" />
        </div>
      )
    }
    return (
      <div className="login-screen">
        <div className="login-cuerpo">
        <main>
          <div className="login-logo">
            <img src={logoSistema} alt="A-WAY" />
          </div>
          <p>No tienes una liga asignada o vigente. Debes comunicarte con el administrador.</p>
          {administrativo && (
            <button
              type="button"
              onClick={() => {
                const liga = profile.memberships.find((item) => item.role === 'ADMINISTRATIVO')?.leagueId
                if (liga) {
                  setLeagueId(liga)
                  fijarLigaSeleccionada(liga)
                }
                setPagoVencido(true)
              }}
            >
              Realizar nuevo pago
            </button>
          )}
        </main>
        </div>
        <AppFooter className="login-pie" />
      </div>
    )
  }

  const current = sections.find((item) => item.id === section) ?? sections[0]

  return (
    <div className="app">
    <div className="shell">
      <aside className="sidebar">
        <div className="brand">
          <img src={logoSistema} alt="A-WAY" />
        </div>
        <nav aria-label="Principal">
          {menuGroups.map((group) => {
            const opcionVisible = (id: SectionId) => {
              if (opcionMaster(id)) {
                return profile.master
              }
              if (id === 'pago-suscripcion' || id === 'usuarios-liga') {
                return !profile.master && (profile.opciones ?? []).includes(id)
              }
              if (profile.master) {
                return true
              }
              return (profile.opciones ?? []).includes(id)
            }
            const seccionesDe = (id: SectionId) => {
              const item = sections.find((sectionItem) => sectionItem.id === id)
              if (!item || !opcionVisible(item.id)) {
                return []
              }
              return [item]
            }
            const items = group.ids.flatMap((nodo) => typeof nodo === 'string' ? seccionesDe(nodo) : nodo.ids.flatMap(seccionesDe))
            if (items.length === 0) {
              return null
            }
            if (items.length === 1 && items[0].id === 'inicio') {
              return (
                <button
                  key={group.label}
                  type="button"
                  aria-current={section === 'inicio' ? 'page' : undefined}
                  onClick={() => setSection('inicio')}
                >
                  <IconoMenu nombre="Inicio" />
                  Inicio
                </button>
              )
            }
            const active = items.some((item) => item.id === section)
            return (
              <div
                key={group.label}
                className={openMenu === group.label ? 'menu-group is-open' : 'menu-group'}
              >
                <button
                  type="button"
                  className={active ? 'is-current' : undefined}
                  aria-expanded={openMenu === group.label}
                  aria-haspopup="true"
                  onClick={() => {
                    const abrir = openMenu !== group.label
                    setOpenMenu(abrir ? group.label : null)
                    setOpenSubmenu(null)
                  }}
                >
                  <IconoMenu nombre={group.label} />
                  {group.label}
                </button>
                <div className="menu-tree" role="group" aria-label={group.label}>
                  {group.ids.map((nodo) => {
                    if (typeof nodo === 'string') {
                      const item = seccionesDe(nodo)[0]
                      if (!item) {
                        return null
                      }
                      return (
                        <button
                          key={item.id}
                          type="button"
                          aria-current={item.id === section ? 'page' : undefined}
                          onClick={() => abrirSeccion(item.id)}
                        >
                          <IconoMenu nombre={item.label} />
                          {item.label}
                        </button>
                      )
                    }
                    const hijos = nodo.ids.flatMap(seccionesDe)
                    if (hijos.length === 0) {
                      return null
                    }
                    const submenuAbierto = openSubmenu === nodo.label
                    const submenuActivo = hijos.some((item) => item.id === section)
                    return (
                      <div
                        key={nodo.label}
                        className={submenuAbierto ? 'menu-group is-open' : 'menu-group'}
                      >
                        <button
                          type="button"
                          className={submenuActivo ? 'is-current' : undefined}
                          aria-expanded={submenuAbierto}
                          aria-haspopup="true"
                          onClick={() => {
                            setOpenSubmenu(submenuAbierto ? null : nodo.label)
                          }}
                        >
                          <IconoMenu nombre={nodo.label} />
                          {nodo.label}
                        </button>
                        <div className="menu-tree" role="group" aria-label={nodo.label}>
                          {hijos.map((item) => (
                            <button
                              key={item.id}
                              type="button"
                              aria-current={item.id === section ? 'page' : undefined}
                              onClick={() => abrirSeccion(item.id)}
                            >
                              <IconoMenu nombre={item.label} />
                              {item.label}
                            </button>
                          ))}
                        </div>
                      </div>
                    )
                  })}
                </div>
              </div>
            )
          })}
        </nav>
      </aside>
      <div className="content">
        <header className="topbar">
          <div className="session">
          <label>
            Liga
            <span className="combo-medida">
              <select
                value={leagueId}
                disabled={leagues.length === 0}
                onChange={(event) => setLeagueId(event.target.value)}
              >
                {leagues.map((league) => (
                  <option key={league.id} value={league.id}>{league.name}</option>
                ))}
              </select>
              <span aria-hidden="true">{leagues.reduce((mayor, league) => league.name.length > mayor.length ? league.name : mayor, 'Liga')}</span>
            </span>
            {leagueId && (
              <LogoLiga
                id={leagueId}
                hasLogo={leagues.some((league) => league.id === leagueId && league.hasLogo)}
                stamp={scopeVersion}
              />
            )}
          </label>
          <label>
            Edición
            <span className="combo-medida">
              <select value={editionId} onChange={(event) => setEditionId(event.target.value)}>
                {editions.map((edition) => (
                  <option key={edition.id} value={edition.id}>{edition.name}</option>
                ))}
              </select>
              <span aria-hidden="true">{editions.reduce((mayor, edition) => edition.name.length > mayor.length ? edition.name : mayor, 'Edición')}</span>
            </span>
          </label>
          <span className="reloj">{reloj(ahora)}</span>
          {profile.master && (
            <AlertaPagos
              recarga={alertaVersion}
              onAbrir={(idSuscripcion) => {
                setSuscripcionAlerta(idSuscripcion)
                abrirSeccion('validar-suscripciones')
              }}
            />
          )}
          <span className="session-usuario">
            <FotoSesion
              hasFoto={profile.hasFoto}
              onActualizada={(siguiente) => setProfile((actual) => (actual ? { ...siguiente, opciones: actual.opciones, funcionalidades: actual.funcionalidades } : siguiente))}
            />
            {profile.displayName}
          </span>
          <button type="button" onClick={onLogout}>
            Salir
          </button>
          </div>
        </header>
        <main className={`workspace${section === 'ligas' || section === 'ediciones' || section === 'categorias' || section === 'calendario' || section === 'horarios' || section === 'resultados' || section === 'goles' || section === 'tabla' || section === 'suspensiones' || section === 'usuarios' || section === 'usuarios-liga' || section === 'menu-roles' || section === 'funcionalidades-roles' || section === 'asignar-segundo-factor' || section === 'cambio-clave' || section === 'segundo-factor' ? ' estrecho' : ''}${section === 'inicio' ? ' inicio' : ''}${section === 'resultados' ? ' resultados' : ''}${section === 'usuarios' || section === 'usuarios-liga' ? ' usuarios' : ''}${section === 'pago-suscripcion' ? ' pago-suscripcion' : ''}`}>
        <h1>
          <IconoMenu nombre={current.label} />
          {current.label}
        </h1>
        {section !== 'inicio' && <p>{current.summary}</p>}
        {section === 'inicio' && (
          <>
            <p className="accesos-titulo"><span aria-hidden="true">★</span> Accesos directos</p>
            <div className="accesos-inicio">
            {accesosUsados(profile.username, (id) => {
              if (opcionMaster(id)) {
                return profile.master
              }
              if (id === 'pago-suscripcion' || id === 'usuarios-liga') {
                return !profile.master && (profile.opciones ?? []).includes(id)
              }
              if (profile.master) {
                return true
              }
              return (profile.opciones ?? []).includes(id)
            }).map((item) => (
              <button key={item.id} type="button" onClick={() => abrirSeccion(item.id)}>
                <IconoMenu nombre={item.label} />
                <span>{item.label}</span>
              </button>
            ))}
            </div>
          </>
        )}
        {section === 'ligas' && <LeagueScreen profile={profile} leagueId={leagueId} onScopeChange={refreshScope} />}
        {section === 'ediciones' && <EditionScreen profile={profile} leagueId={leagueId} onScopeChange={refreshScope} />}
        {section === 'categorias' && <CategoryScreen profile={profile} editionId={editionId} />}
        {section === 'equipos' && <TeamScreen profile={profile} leagueId={leagueId} editionId={editionId} />}
        {section === 'jugadores' && (
          <PlayerScreen
            key={`${leagueId}-${editionId}-${equipoJugadores?.categoryId ?? ''}-${equipoJugadores?.teamId ?? ''}`}
            profile={profile}
            leagueId={leagueId}
            editionId={editionId}
            equipoInicial={equipoJugadores}
          />
        )}
        {section === 'inscripciones' && (
          <InscripcionScreen key={`${leagueId}-${editionId}`} profile={profile} leagueId={leagueId} editionId={editionId} />
        )}
        {section === 'refuerzos' && (
          <RefuerzoScreen
            key={`${leagueId}-${editionId}`}
            profile={profile}
            leagueId={leagueId}
            editionId={editionId}
            onAbrirPlantel={(equipo) => abrirSeccion('jugadores', equipo)}
          />
        )}
        {section === 'grupos' && <GruposScreen profile={profile} editionId={editionId} />}
        {section === 'fases' && <FasesScreen profile={profile} editionId={editionId} />}
        {section === 'clasificacion' && (
          <ClasificacionScreen
            key={editionId}
            editionId={editionId}
            leagueId={leagueId}
            leagueName={leagues.find((league) => league.id === leagueId)?.name ?? ''}
            hasLogo={leagues.some((league) => league.id === leagueId && league.hasLogo)}
            editionName={editions.find((edition) => edition.id === editionId)?.name ?? ''}
            logoVersion={scopeVersion}
          />
        )}
        {section === 'calendario' && (
          <CalendarioScreen
            profile={profile}
            editionId={editionId}
            editionName={editions.find((edition) => edition.id === editionId)?.name ?? ''}
          />
        )}
        {section === 'horarios' && <HorariosScreen profile={profile} editionId={editionId} leagueId={leagueId} />}
        {section === 'resultados' && <ResultadosScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'goles' && <GoleadoresScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'tabla' && <TablaScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'arbitros' && <ArbitrosScreen profile={profile} leagueId={leagueId} />}
        {section === 'catalogo-tarjetas' && <TarjetasCatalogoScreen profile={profile} leagueId={leagueId} />}
        {section === 'sanciones-jugador' && <SancionesJugadorScreen profile={profile} leagueId={leagueId} />}
        {section === 'suspensiones' && <SuspensionesScreen key={leagueId} profile={profile} leagueId={leagueId} />}
        {section === 'suspensiones-jugador' && <SuspensionesJugadorScreen key={editionId} editionId={editionId} leagueId={leagueId} />}
        {section === 'sanciones-equipo' && <SancionesEquipoScreen key={editionId} editionId={editionId} />}
        {section === 'canchas' && <CanchasScreen profile={profile} leagueId={leagueId} />}
        {section === 'desempate-goleadores' && <DesempateGoleadoresScreen key={editionId} profile={profile} editionId={editionId} />}
        {section === 'desempate-equipos' && <DesempateEquiposScreen key={editionId} profile={profile} editionId={editionId} />}
        {section === 'publicaciones' && <PublicacionesScreen key={leagueId} profile={profile} leagueId={leagueId} editionId={editionId} />}
        {section === 'tiktok-videos' && (
          <TikTokVideosScreen key={`${leagueId}-${editionId}`} profile={profile} leagueId={leagueId} editionId={editionId} />
        )}
        {section === 'usuarios' && <UsuariosScreen key={leagueId} profile={profile} leagueId={leagueId} />}
        {section === 'usuarios-liga' && <UsuariosLigaScreen key={leagueId} leagueId={leagueId} />}
        {section === 'planes-suscripcion' && <PlanesSuscripcionScreen profile={profile} />}
        {section === 'validar-suscripciones' && (
          <ValidarSuscripcionesScreen
            key={suscripcionAlerta || 'validar'}
            profile={profile}
            idSuscripcionInicial={suscripcionAlerta}
            onPendientesCambio={() => setAlertaVersion((actual) => actual + 1)}
          />
        )}
        {section === 'reporte-pagos' && <ReportePagosScreen profile={profile} />}
        {section === 'pago-suscripcion' && <PagoSuscripcionScreen />}
        {section === 'menu-roles' && <MenuRolesScreen profile={profile} leagueId={leagueId} />}
        {section === 'funcionalidades-roles' && <FuncionalidadesRolesScreen profile={profile} leagueId={leagueId} />}
        {section === 'asignar-segundo-factor' && <AsignarSegundoFactorScreen profile={profile} leagueId={leagueId} />}
        {section === 'cambio-clave' && <CambioClaveScreen />}
        {section === 'segundo-factor' && <SegundoFactorScreen />}
      </main>
      </div>
    </div>
    <DialogoSegundoFactor />
    <AppFooter className="pie" />
    </div>
  )
}

export default App


