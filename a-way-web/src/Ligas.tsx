import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react'
import { api } from './api'
import { aDia, FechaCampo } from './Fecha'
import { useFocoEdicion } from './foco'
import { puedeFuncionalidad } from './funcionalidades'
import { canWrite, LogoLiga, type League, type Profile, type ScopeChange } from './catalogoComun'

type TikTokOauthEstado = {
  conectada: boolean
  openId: string | null
  displayName: string | null
  username: string | null
  avatarUrl: string | null
}
export function LeagueScreen({ profile, onScopeChange }: { profile: Profile; leagueId: string; onScopeChange: ScopeChange }) {
  const [rows, setRows] = useState<League[]>([])
  const [editing, setEditing] = useState<League | null>(null)
  const formEdicion = useFocoEdicion(editing?.id ?? null)
  const [name, setName] = useState('')
  const [validFrom, setValidFrom] = useState('')
  const [validUntil, setValidUntil] = useState('')
  const [active, setActive] = useState(true)
  const [logo, setLogo] = useState<string | null>(null)
  const [logoType, setLogoType] = useState<string | null>(null)
  const [clearLogo, setClearLogo] = useState(false)
  const [imagenPlantilla, setImagenPlantilla] = useState('fondo-default.jpg')
  const [logoStamp, setLogoStamp] = useState(0)
  const [filtroNombre, setFiltroNombre] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('ACTIVA')
  const [consultaNombre, setConsultaNombre] = useState('')
  const [consultaEstado, setConsultaEstado] = useState('ACTIVA')
  const [error, setError] = useState<string | null>(null)
  const [tiktok, setTiktok] = useState<TikTokOauthEstado | null>(null)
  const [tiktokBusy, setTiktokBusy] = useState(false)
  const writable = canWrite(profile)
  const ligas = rows.filter((row) => {
    const texto = consultaNombre.trim().toLowerCase()
    if (texto && !row.name.toLowerCase().includes(texto)) {
      return false
    }
    if (consultaEstado === 'ACTIVA') {
      return row.active
    }
    if (consultaEstado === 'INACTIVA') {
      return !row.active
    }
    return true
  })

  async function load() {
    setRows(await api<League[]>('/api/leagues'))
    setLogoStamp(Date.now())
  }

  async function loadTiktok(ligaId: string) {
    setTiktok(await api<TikTokOauthEstado>(`/api/tiktok/oauth/estado?leagueId=${ligaId}`))
  }

  useEffect(() => {
    load().catch((reason: Error) => setError(reason.message))
  }, [])

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    if (params.get('tiktok') === 'ok') {
      const liga = params.get('leagueId')
      window.history.replaceState({}, '', window.location.pathname)
      if (liga) {
        loadTiktok(liga).catch((reason: Error) => setError(reason.message))
      }
    }
  }, [])

  function reset() {
    setEditing(null)
    setName('')
    setValidFrom('')
    setValidUntil('')
    setActive(true)
    setLogo(null)
    setLogoType(null)
    setClearLogo(false)
    setImagenPlantilla('fondo-default.jpg')
    setTiktok(null)
  }

  function edit(row: League) {
    setEditing(row)
    setName(row.name)
    setValidFrom(row.validFrom)
    setValidUntil(row.validUntil)
    setActive(row.active)
    setLogo(null)
    setLogoType(null)
    setClearLogo(false)
    setImagenPlantilla(row.imagenPlantilla || 'fondo-default.jpg')
    setTiktok(null)
    loadTiktok(row.id).catch((reason: Error) => setError(reason.message))
  }

  async function conectarTiktok() {
    if (!editing) return
    setTiktokBusy(true)
    setError(null)
    try {
      const { url } = await api<{ url: string }>(`/api/tiktok/oauth/url?leagueId=${editing.id}`)
      window.location.href = url
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo iniciar OAuth de TikTok')
      setTiktokBusy(false)
    }
  }

  async function desconectarTiktok() {
    if (!editing) return
    setTiktokBusy(true)
    setError(null)
    try {
      await api(`/api/tiktok/oauth?leagueId=${editing.id}`, { method: 'DELETE' })
      await loadTiktok(editing.id)
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo desconectar TikTok')
    } finally {
      setTiktokBusy(false)
    }
  }

  function onLogo(event: ChangeEvent<HTMLInputElement>) {
    const file = event.target.files?.[0]
    if (!file) {
      return
    }
    if (file.size > 2_000_000) {
      setError('El logo debe pesar como máximo 2 MB')
      event.target.value = ''
      return
    }
    const reader = new FileReader()
    reader.onload = () => {
      const dataUrl = typeof reader.result === 'string' ? reader.result : null
      const declared = (file.type || dataUrl?.slice(5, dataUrl.indexOf(';')) || '').toLowerCase()
      const type = declared === 'image/jpg' || declared === 'image/pjpeg' ? 'image/jpeg' : declared
      setLogo(dataUrl)
      setLogoType(type)
      setClearLogo(false)
      setError(null)
    }
    reader.readAsDataURL(file)
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    const body = { name, validFrom, validUntil, active, logoBase64: logo, logoContentType: logoType, clearLogo, imagenPlantilla }
    try {
      const saved = editing
        ? await api<League>(`/api/leagues/${editing.id}`, { method: 'PUT', body: JSON.stringify(body) })
        : await api<League>('/api/leagues', { method: 'POST', body: JSON.stringify(body) })
      reset()
      await load()
      onScopeChange({ leagueId: saved.id })
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo guardar')
    }
  }

  async function remove(row: League) {
    setError(null)
    try {
      await api(`/api/leagues/${row.id}`, { method: 'DELETE' })
      if (editing?.id === row.id) {
        reset()
      }
      await load()
      onScopeChange()
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'No se pudo inactivar')
    }
  }

  function consultar(event: FormEvent) {
    event.preventDefault()
    setConsultaNombre(filtroNombre)
    setConsultaEstado(filtroEstado)
  }

  return (
    <section className="catalog">
      <form className="filtros" onSubmit={consultar}>
        <label>
          Nombre
          <input value={filtroNombre} onChange={(event) => setFiltroNombre(event.target.value)} />
        </label>
        <label>
          Estado
          <select value={filtroEstado} onChange={(event) => setFiltroEstado(event.target.value)}>
            <option value="ACTIVA">Activa</option>
            <option value="INACTIVA">Inactiva</option>
            <option value="">Todos</option>
          </select>
        </label>
        <button type="submit">Consultar</button>
      </form>
      <table>
        <thead>
          <tr>
            <th>Nombre</th>
            <th>Desde</th>
            <th>Hasta</th>
            <th>Estado</th>
            <th>Logo</th>
            {writable && <th></th>}
          </tr>
        </thead>
        <tbody>
          {ligas.map((row) => (
            <tr key={row.id}>
              <td>{row.name}</td>
              <td>{aDia(row.validFrom)}</td>
              <td>{aDia(row.validUntil)}</td>
              <td>{row.active ? 'Activa' : 'Inactiva'}</td>
              <td>
                <LogoLiga id={row.id} hasLogo={row.hasLogo} stamp={logoStamp} />
              </td>
              {writable && (
                <td className="actions">
                  {puedeFuncionalidad('ligas:editar') && <button type="button" onClick={() => edit(row)}>Editar</button>}
                  {profile.master && row.active && puedeFuncionalidad('ligas:inactivar') && <button type="button" className="ghost" onClick={() => remove(row)}>Inactivar</button>}
                </td>
              )}
            </tr>
          ))}
          {ligas.length === 0 && (
            <tr>
              <td colSpan={writable ? 6 : 5}>No hay ligas.</td>
            </tr>
          )}
        </tbody>
      </table>
      {(profile.master || editing) && writable && (editing ? puedeFuncionalidad('ligas:editar') || puedeFuncionalidad('ligas:guardar') : puedeFuncionalidad('ligas:guardar')) && (
        <form ref={formEdicion} onSubmit={onSubmit}>
          <h2>{editing ? 'Editar liga' : 'Nueva liga'}</h2>
          <label>
            Nombre
            <input value={name} onChange={(event) => setName(event.target.value)} required />
          </label>
          <label>
            Vigencia desde
            <FechaCampo value={validFrom || null} required onChange={(fecha) => setValidFrom(fecha ?? '')} />
          </label>
          <label>
            Vigencia hasta
            <FechaCampo value={validUntil || null} required onChange={(fecha) => setValidUntil(fecha ?? '')} />
          </label>
          <label className="check">
            <input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} />
            Activa
          </label>
          <label>
            Logo
            <input key={editing?.id ?? 'nueva'} type="file" accept="image/jpeg,image/png,image/webp,image/gif" onChange={onLogo} />
          </label>
          {logo ? (
            <img className="league-logo preview" alt="" src={logo} />
          ) : (
            <LogoLiga
              id={editing?.id}
              hasLogo={Boolean(editing?.hasLogo) && !clearLogo}
              stamp={logoStamp}
              className="league-logo preview"
            />
          )}
          {editing?.hasLogo && (
            <label className="check">
              <input type="checkbox" checked={clearLogo} onChange={(event) => setClearLogo(event.target.checked)} />
              Quitar logo
            </label>
          )}
          <label>
            Imagen plantilla
            <input value={imagenPlantilla} required onChange={(event) => setImagenPlantilla(event.target.value)} />
          </label>
          {editing && (
            <details className="formato-grupo tiktok-liga-bloque">
              <summary>
                TikTok
                <span className="tiktok-liga-resumen">
                  {tiktok?.conectada
                    ? ` · @${tiktok.username || tiktok.displayName || 'cuenta'}`
                    : ' · No conectada'}
                </span>
              </summary>
              <div className="tiktok-cuenta">
                {tiktok?.conectada ? (
                  <>
                    {tiktok.avatarUrl && <img src={tiktok.avatarUrl} alt="" />}
                    <span>
                      Conectada: @{tiktok.username || tiktok.displayName || 'cuenta'}
                    </span>
                    {puedeFuncionalidad('ligas:tiktok-conectar') && (
                    <button type="button" disabled={tiktokBusy} onClick={conectarTiktok}>
                      Cambiar cuenta
                    </button>
                    )}
                    {puedeFuncionalidad('ligas:tiktok-desconectar') && (
                    <button type="button" className="ghost" disabled={tiktokBusy} onClick={desconectarTiktok}>
                      Desconectar
                    </button>
                    )}
                  </>
                ) : (
                  <>
                    <span>No conectada</span>
                    {puedeFuncionalidad('ligas:tiktok-conectar') && (
                    <button type="button" disabled={tiktokBusy} onClick={conectarTiktok}>
                      Conectar cuenta
                    </button>
                    )}
                  </>
                )}
              </div>
              <p>La cuenta queda guardada para esta liga y se usa al enviar videos a borradores.</p>
            </details>
          )}
          <div className="actions">
            {puedeFuncionalidad('ligas:guardar') && <button type="submit">Guardar</button>}
            {editing && <button type="button" className="ghost" onClick={reset}>Cancelar</button>}
          </div>
          {error && <p className="down">{error}</p>}
        </form>
      )}
    </section>
  )
}


