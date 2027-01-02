export function IconoMenu({ nombre }: { nombre: string }) {
  const trazo = {
    fill: 'none',
    stroke: 'currentColor',
    strokeWidth: 1.8,
    strokeLinecap: 'round' as const,
    strokeLinejoin: 'round' as const,
  }
  let dibujo
  switch (nombre) {
    case 'Inicio':
      dibujo = <path {...trazo} d="M4 10.5 12 4l8 6.5V20H15v-6H9v6H4z" />
      break
    case 'Competencia':
      dibujo = <path {...trazo} d="M8 4h8v3a4 4 0 0 1-8 0zm4 7v3m-4 6h8M7 20h10" />
      break
    case 'Ligas':
      dibujo = <path {...trazo} d="M12 3 5 6v6c0 4.5 3 7 7 8 4-1 7-3.5 7-8V6z" />
      break
    case 'Ediciones':
      dibujo = <><rect {...trazo} x="4" y="5" width="16" height="15" rx="2" /><path {...trazo} d="M8 3v4M16 3v4M4 10h16" /></>
      break
    case 'Categorías':
      dibujo = <path {...trazo} d="M4 8h10l6 4-6 4H4z" />
      break
    case 'Inscripción':
    case 'Inscripción equipo':
      dibujo = <><path {...trazo} d="M8 3h6l4 4v14H8z" /><path {...trazo} d="M14 3v4h4M10 13h6M10 17h4" /></>
      break
    case 'Inscripción refuerzo':
      dibujo = <><circle {...trazo} cx="10" cy="8" r="3" /><path {...trazo} d="M4 19c1-3 3.2-4.5 6-4.5M17 11v6M14 14h6" /></>
      break
    case 'Club':
    case 'Jugadores':
      dibujo = <><circle {...trazo} cx="12" cy="8" r="3" /><path {...trazo} d="M5 19c1.2-3 3.6-4.5 7-4.5s5.8 1.5 7 4.5" /></>
      break
    case 'Equipos':
      dibujo = <path {...trazo} d="M12 3 5 6v6c0 4.5 3 7 7 8 4-1 7-3.5 7-8V6z" />
      break
    case 'Fixture':
    case 'Grupos':
      dibujo = <><rect {...trazo} x="4" y="4" width="7" height="7" rx="1" /><rect {...trazo} x="13" y="4" width="7" height="7" rx="1" /><rect {...trazo} x="4" y="13" width="7" height="7" rx="1" /><rect {...trazo} x="13" y="13" width="7" height="7" rx="1" /></>
      break
    case 'Fases':
      dibujo = <path {...trazo} d="M7 5h4v4H7zM7 15h4v4H7zM13 10h4v4h-4zM11 7h2M11 17h2M13 12H11" />
      break
    case 'Clasificación':
      dibujo = <path {...trazo} d="M5 5h5v4H5zM14 5h5v4h-5zM5 15h5v4H5zM14 15h5v4h-5zM10 7h4M10 17h4M12 7v10" />
      break
    case 'Calendario':
      dibujo = <><rect {...trazo} x="4" y="5" width="16" height="15" rx="2" /><path {...trazo} d="M8 3v4M16 3v4M4 10h16M8 14h2M12 14h2M16 14h0M8 17h2" /></>
      break
    case 'Horarios':
      dibujo = <><circle {...trazo} cx="12" cy="12" r="8" /><path {...trazo} d="M12 8v5l3 2" /></>
      break
    case 'Jornada':
      dibujo = <path {...trazo} d="M6 4v16M6 5h9l-2 3 2 3H6" />
      break
    case 'Resultados':
      dibujo = (
        <text x="12" y="16" fill="currentColor" stroke="none" fontSize="10" fontWeight="700" textAnchor="middle">2-1</text>
      )
      break
    case 'Goleadores':
      dibujo = (
        <path
          fill="currentColor"
          d="M5.55 22.025q-.8 0-1.537-.3t-1.313-.9l-.175-.175q-.225-.2-.287-.5t.062-.575l1.55-3.95l2.325.8q.3.1.575-.037t.375-.438q.125-.275-.012-.55T6.7 15l-2.3-.775l.425-1.1l2.425.825q.3.1.575-.038t.375-.437q.1-.275-.025-.55t-.4-.375l-2.4-.825l.425-1.1l2.5.85q.3.125.575-.012t.375-.438q.125-.3-.013-.562t-.412-.388L6.35 9.25l.8-2.05q.2-.5.688-.762T8.85 6.3l1.45.275q.425.075.8-.062t.675-.438q.325-.35.45-.775t0-.85l-.125-.375q-.125-.4-.037-.812t.387-.713l1.075-1.075q.425-.45 1.063-.45t1.062.425l4.525 4.6q.55.575.563 1.363t-.513 1.362l.475.475q.15.175.263.363t.112.387q0 .175-.075.35t-.275.375q-.3.275-.712.288t-.713-.288l-.45-.475l-.7.725l.45.45q.275.275.275.7t-.275.7q-.3.275-.712.288t-.713-.288l-.45-.425l-2.8 2.85l.425.4q.3.3.3.713t-.3.712q-.3.275-.712.288t-.713-.288l-.4-.425l-.7.725l.4.4q.275.275.275.7t-.275.7q-.3.275-.712.287t-.713-.287l-.4-.375l-.7.7l.4.375q.275.3.275.713t-.275.712q-.3.275-.712.288t-.713-.288l-.4-.4q-.575.575-1.263.85t-1.462.275"
        />
      )
      break
    case 'Desempate goleadores':
      dibujo = (
        <svg x="0" y="0" width="24" height="24" viewBox="0 0 100 100" aria-hidden="true">
          <defs>
            <clipPath id={`icono-balon-${nombre.replace(/\s/g, '-')}`}>
              <circle cx="50" cy="50" r="46" />
            </clipPath>
          </defs>
          <circle cx="50" cy="50" r="46" fill="none" stroke="currentColor" strokeWidth="4" />
          <g clipPath={`url(#icono-balon-${nombre.replace(/\s/g, '-')})`} fill="none" stroke="currentColor" strokeWidth="3.2" strokeLinejoin="round">
            <polygon points="50,34 65.22,45.06 59.4,62.94 40.6,62.94 34.78,45.06" />
            <polygon points="50,34 51.97,15.29 69.16,7.64 84.38,18.7 82.41,37.41 65.22,45.06" />
            <polygon points="65.22,45.06 83.62,41.15 96.2,55.12 90.39,73.01 72,76.92 59.41,62.95" />
            <polygon points="59.4,62.94 68.81,79.23 59.41,95.52 40.6,95.53 31.19,79.24 40.59,62.95" />
            <polygon points="40.6,62.94 28.02,76.93 9.61,73.02 3.79,55.13 16.37,41.14 34.78,45.05" />
            <polygon points="34.78,45.06 17.59,37.41 15.62,18.7 30.84,7.64 48.03,15.29 50,34" />
          </g>
        </svg>
      )
      break
    case 'Tabla':
      dibujo = <path {...trazo} d="M5 6h14M5 12h14M5 18h14M8 6v12" />
      break
    case 'Suspender jugador':
      dibujo = <><circle {...trazo} cx="10" cy="8" r="3" /><path {...trazo} d="M4 19c1-3 3-4.5 6-4.5M16 13l4 4M20 13l-4 4" /></>
      break
    case 'Sanciones a equipos':
      dibujo = <><path {...trazo} d="M5 7h14M5 12h10M5 17h7" /><path {...trazo} d="M16 15l4 4M20 15l-4 4" /></>
      break
    case 'Administración':
      dibujo = <><circle {...trazo} cx="12" cy="12" r="3" /><path {...trazo} d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.5 1.5M16.9 16.9l1.5 1.5M18.4 5.6l-1.5 1.5M7.1 16.9l-1.5 1.5" /></>
      break
    case 'Suscripción':
      dibujo = <><rect {...trazo} x="4" y="6" width="16" height="12" rx="1.5" /><path {...trazo} d="M4 10h16M8 14h4" /></>
      break
    case 'Seguridad':
      dibujo = <><rect {...trazo} x="6" y="11" width="12" height="9" rx="1.5" /><path {...trazo} d="M8.5 11V8a3.5 3.5 0 0 1 7 0v3" /></>
      break
    case 'Usuario':
      dibujo = <><circle {...trazo} cx="12" cy="8" r="3" /><path {...trazo} d="M5 19c1.2-3 3.6-4.5 7-4.5s5.8 1.5 7 4.5" /></>
      break
    case 'Usuarios de la liga':
      dibujo = <><circle {...trazo} cx="9" cy="8" r="2.5" /><path {...trazo} d="M4 18c.8-2.4 2.6-3.6 5-3.6s4.2 1.2 5 3.6" /><circle {...trazo} cx="16.5" cy="9" r="2" /><path {...trazo} d="M15 18c.5-1.6 1.6-2.5 3.2-2.5 1.2 0 2.1.5 2.8 1.4" /></>
      break
    case 'Planes':
      dibujo = <><rect {...trazo} x="4" y="5" width="16" height="14" rx="1.5" /><path {...trazo} d="M8 9h8M8 12h8M8 15h5" /></>
      break
    case 'Validar suscripciones':
      dibujo = <><rect {...trazo} x="5" y="3" width="14" height="18" rx="1.5" /><path {...trazo} d="M8 8h8M8 12h5" /><path {...trazo} d="m9 16 2 2 4-4" /></>
      break
    case 'Reporte de pagos':
      dibujo = <><rect {...trazo} x="4" y="4" width="16" height="16" rx="1.5" /><path {...trazo} d="M8 9h8M8 12h8M8 15h5" /></>
      break
    case 'Pagos':
      dibujo = <><rect {...trazo} x="3" y="6" width="18" height="12" rx="1.5" /><path {...trazo} d="M3 10h18M7 14h4" /></>
      break
    case 'Menú Roles':
      dibujo = <><path {...trazo} d="M9 7h10M9 12h10M9 17h10" /><path {...trazo} d="m4 7 1.2 1.2L7.5 6M4 12l1.2 1.2L7.5 11M4 17l1.2 1.2L7.5 16" /></>
      break
    case 'Asignar Segundo Factor a funcionalidades':
      dibujo = <><rect {...trazo} x="7" y="3" width="10" height="18" rx="2" /><path {...trazo} d="M10 18h4M9 8h6" /><path {...trazo} d="m9 13 2 2 4-4" /></>
      break
    case 'Funcionalidades por rol':
      dibujo = <><rect {...trazo} x="3.5" y="4" width="7" height="6" rx="1" /><rect {...trazo} x="13.5" y="4" width="7" height="6" rx="1" /><rect {...trazo} x="8.5" y="14" width="7" height="6" rx="1" /><path {...trazo} d="M7 10v2.5h10V10M12 12.5V14" /></>
      break
    case 'Cambio de clave':
      dibujo = <><circle {...trazo} cx="8" cy="15" r="3" /><path {...trazo} d="M10.5 15H20v2.5M17 15v2.5" /></>
      break
    case 'Segundo factor':
      dibujo = <><rect {...trazo} x="7" y="3" width="10" height="18" rx="2" /><path {...trazo} d="M10 18h4M9 8h6M9 11h6M9 14h3" /></>
      break
    case 'General':
      dibujo = <path {...trazo} d="M4 8h10M18 8h2M4 16h2M10 16h10M14 6v4M8 14v4" />
      break
    case 'Canchas':
      dibujo = <><rect {...trazo} x="3" y="6" width="18" height="12" rx="1" /><path {...trazo} d="M12 6v12M3 12h18" /></>
      break
    case 'Árbitros':
      dibujo = <path {...trazo} d="M8 8a4 4 0 1 1 6 3.5V14H10v-2.5A4 4 0 0 1 8 8zM9 17h6M10 20h4" />
      break
    case 'Disciplina':
    case 'Tarjetas':
      dibujo = <rect {...trazo} x="7" y="3" width="10" height="18" rx="1.5" />
      break
    case 'Multas económicas':
      dibujo = <><circle {...trazo} cx="12" cy="12" r="8" /><path {...trazo} d="M12 7v10M9.5 9.5c.6-1 1.4-1.5 2.5-1.5 1.4 0 2.5.8 2.5 2s-1 2-2.5 2-2.5.8-2.5 2 1.1 2 2.5 2c1.1 0 1.9-.5 2.5-1.5" /></>
      break
    case 'Suspensiones':
      dibujo = <><circle {...trazo} cx="12" cy="12" r="8" /><path {...trazo} d="m7 7 10 10" /></>
      break
    case 'Criterio de desempate':
    case 'Desempate equipos':
      dibujo = <path {...trazo} d="M12 4v16M8 20h8M6 8h4l2-3 2 3h4M6 8l-2 5h6zM18 8l-2 5h6z" />
      break
    case 'Publicaciones':
    case 'Gráficos':
      dibujo = <><rect {...trazo} x="4" y="5" width="16" height="14" rx="2" /><circle {...trazo} cx="9" cy="10" r="1.5" /><path {...trazo} d="m4 16 5-4 3 3 2-2 6 5" /></>
      break
    case 'Videos TikTok':
      dibujo = <><rect {...trazo} x="5" y="3" width="14" height="18" rx="2" /><path {...trazo} d="M10 9.5v5l4-2.5z" /></>
      break
    default:
      return null
  }
  return (
    <svg className="menu-icono" viewBox="0 0 24 24" aria-hidden="true">
      {dibujo}
    </svg>
  )
}
