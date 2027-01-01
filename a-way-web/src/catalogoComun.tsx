import { useEffect, useState } from 'react'

export type Profile = {
  master: boolean
  memberships: { role: string }[]
}

export type League = {
  id: string
  name: string
  validFrom: string
  validUntil: string
  active: boolean
  hasLogo: boolean
  imagenPlantilla: string
}

export type Edition = {
  id: string
  leagueId: string
  leagueName: string
  name: string
  startsOn: string
  endsOn: string
}

export type Category = {
  id: string
  editionId: string
  editionName: string
  leagueId: string
  leagueName: string
  name: string
  maxPlayers: number
  cantidadGrupos: number
  equiposPorGrupo: number | null
  cantidadFases: number
  valorPagoPartido: number
  valorCobroEquipo: number
  valorPagoSinPito: number
  estado: string
}

export type Team = {
  id: string
  leagueId: string
  leagueName: string
  name: string
  nombreRepresentante: string | null
  numeroTelefono: string | null
  estado: string
  eliminado: boolean
  idJornadaEliminacion: string | null
  jornadaEliminacion: string | null
  hasLogo: boolean
  totalJugadores: number
  categorias?: { id: string; nombre: string }[]
}

export type ScopeChange = (next?: { leagueId?: string; editionId?: string }) => void

export function etiquetaEstado(estado: string) {
  if (estado === 'BLOQUEADO') return 'Bloqueado'
  if (estado === 'INACTIVO') return 'Inactivo'
  if (estado === 'ELIMINADO') return 'Eliminado'
  return 'Activo'
}

export function whatsappUrl(phone: string | null) {
  let number = (phone ?? '').replace(/\D/g, '')
  if (number.startsWith('00')) {
    number = number.slice(2)
  }
  if (number.startsWith('0') && number.length === 10) {
    number = `593${number.slice(1)}`
  } else if (number.length === 9 && number.startsWith('9')) {
    number = `593${number}`
  }
  return number.length >= 11 ? `https://wa.me/${number}` : null
}

export function LogoLiga({
  id,
  hasLogo,
  stamp,
  className = 'league-logo',
}: {
  id?: string
  hasLogo: boolean
  stamp: number
  className?: string
}) {
  const [falla, setFalla] = useState(false)
  useEffect(() => {
    setFalla(false)
  }, [id, hasLogo, stamp])
  const src = hasLogo && id && !falla ? `/api/leagues/${id}/logo?v=${stamp}` : '/logo-liga-default.svg'
  return (
    <img
      className={className}
      alt=""
      src={src}
      onError={() => {
        if (!falla) setFalla(true)
      }}
    />
  )
}

export function LogoEquipo({ id, hasLogo, stamp, grande = false }: { id?: string; hasLogo: boolean; stamp: number; grande?: boolean }) {
  if (hasLogo && id) {
    return <img className={grande ? 'team-logo preview' : 'team-logo'} alt="" src={`/api/teams/${id}/logo?v=${stamp}`} />
  }
  return (
    <span className={grande ? 'team-logo vacio preview' : 'team-logo vacio'} aria-label="Sin logo">
      <svg viewBox="0 0 64 64" aria-hidden="true">
        <path d="M32 6l20 8v16c0 14-8 24-20 28C20 54 12 44 12 30V14z" fill="none" stroke="currentColor" strokeWidth="3" />
      </svg>
    </span>
  )
}

export function canWrite(profile: Profile) {
  return profile.master || profile.memberships.some((membership) => membership.role === 'ADMINISTRATIVO' || membership.role === 'ASISTENTE')
}
