export const sections = [
  { id: 'inicio', label: 'Inicio', summary: 'Estado de la plataforma y la sesión activa.' },
  { id: 'ligas', label: 'Ligas', summary: 'Alta de ligas, vigencia y acceso. Solo el master crea ligas.' },
  { id: 'ediciones', label: 'Ediciones', summary: 'Temporadas de cada liga.' },
  { id: 'categorias', label: 'Categorías', summary: 'Categorías de una edición, tope de jugadores y criterios de desempate.' },
  { id: 'equipos', label: 'Equipos', summary: 'Clubes de la liga e inscripción a una categoría.' },
  { id: 'jugadores', label: 'Jugadores', summary: 'Ficha del plantel: cédula, nombre, alias, número de camisa, foto y rotación.' },
  { id: 'inscripciones', label: 'Inscripción equipo', summary: 'Carga del archivo de inscripciones y alta de equipos y jugadores por categoría.' },
  { id: 'refuerzos', label: 'Inscripción refuerzo', summary: 'Carga de refuerzos para añadir o reemplazar jugadores en equipos ya inscritos.' },
  { id: 'grupos', label: 'Grupos', summary: 'Grupos de cada categoría y asignación de equipos, a mano o automática.' },
  { id: 'fases', label: 'Fases', summary: 'Fase de grupos, ida y vuelta, y cruces de octavos a final por posición.' },
  { id: 'clasificacion', label: 'Clasificación', summary: 'Cuadro de los equipos clasificados según grupos, tabla y fases.' },
  { id: 'calendario', label: 'Calendario', summary: 'Jornadas, fechas, horarios, cancha y árbitro de cada partido.' },
  { id: 'horarios', label: 'Horarios', summary: 'Cancha y hora de los partidos. Filtra por categoría y fecha, y asigna turnos desde la hora y el intervalo que elijas.' },
  { id: 'resultados', label: 'Resultados', summary: 'Marcador de los partidos de una jornada.' },
  { id: 'goles', label: 'Goleadores', summary: 'Goleadores de una categoría al cierre de la fecha elegida, con el detalle por jornada.' },
  { id: 'tabla', label: 'Tabla', summary: 'Posiciones de una categoría al cierre de la fecha elegida: puntos, diferencia y goles.' },
  { id: 'arbitros', label: 'Árbitros', summary: 'Árbitros de la liga: cédula, nombre, teléfono, foto y contacto por WhatsApp.' },
  { id: 'canchas', label: 'Canchas', summary: 'Canchas de la liga, con búsqueda por descripción y estado.' },
  { id: 'catalogo-tarjetas', label: 'Tarjetas', summary: 'Tipos de tarjeta de la liga: color, costo y jornadas de suspensión.' },
  { id: 'sanciones-jugador', label: 'Multas económicas', summary: 'Sanciones de jugador de la liga: descripción, costo y estado.' },
  { id: 'suspensiones', label: 'Suspensiones', summary: 'Jornadas de suspensión por tarjeta roja, acumulación de amarillas o rojas, y falta grave.' },
  { id: 'suspensiones-jugador', label: 'Suspender jugador', summary: 'Suspensiones pendientes de cada jugador y altas o bajas manuales.' },
  { id: 'sanciones-equipo', label: 'Sanciones a equipos', summary: 'Sanciones de puntos y goles de un equipo, con el motivo y la fecha en que se impusieron.' },
  { id: 'desempate-goleadores', label: 'Desempate goleadores', summary: 'Orden de los criterios de desempate de la tabla de goleadores de la edición.' },
  { id: 'desempate-equipos', label: 'Desempate equipos', summary: 'Orden de los criterios de desempate de la tabla de posiciones de cada grupo.' },
  { id: 'publicaciones', label: 'Gráficos', summary: 'Estilo del gráfico de la liga y descarga de goleadores, resultados, horarios y tabla de posiciones.' },
  { id: 'tiktok-videos', label: 'Videos TikTok', summary: 'Escanea una carpeta, estampa el logo y envía videos a borradores de TikTok.' },
  { id: 'usuarios', label: 'Usuario', summary: 'Usuarios del sistema: estado, rol de la liga y foto.' },
  { id: 'usuarios-liga', label: 'Usuarios de la liga', summary: 'Invita asistentes de tu liga con el correo y reenvía el token.' },
  { id: 'planes-suscripcion', label: 'Planes', summary: 'Catálogo de planes de suscripción: nombre, periodo de vigencia y precio. Solo el master.' },
  { id: 'validar-suscripciones', label: 'Validar suscripciones', summary: 'Suscripciones confirmadas: ver el recibo, validarlo y ampliar la vigencia de la liga. Solo el master.' },
  { id: 'pago-suscripcion', label: 'Pagos', summary: 'Registra un nuevo pago de la suscripción de tu liga. El recibo queda pendiente de validación.' },
  { id: 'reporte-pagos', label: 'Reporte de pagos', summary: 'Consulta los pagos de suscripción con filtros de fecha, liga, estado y periodo. Solo el master.' },
  { id: 'menu-roles', label: 'Menú Roles', summary: 'Opciones del menú habilitadas para cada rol.' },
  { id: 'funcionalidades-roles', label: 'Funcionalidades por rol', summary: 'Acciones de cada opción de menú habilitadas para cada rol.' },
  { id: 'asignar-segundo-factor', label: 'Asignar Segundo Factor a funcionalidades', summary: 'Funcionalidades que piden el código de segundo factor antes de ejecutarse.' },
  { id: 'cambio-clave', label: 'Cambio de clave', summary: 'Cambia la clave de la sesión comprobando la actual y la complejidad exigida.' },
  { id: 'segundo-factor', label: 'Segundo factor', summary: 'Activa o desactiva Google Authenticator y administra los códigos de respaldo.' },
] as const

export type SectionId = (typeof sections)[number]['id']

export type MenuNodo = SectionId | { label: string; ids: readonly SectionId[] }

export const menuGroups: { label: string; ids: readonly MenuNodo[] }[] = [
  { label: 'Inicio', ids: ['inicio'] },
  { label: 'Competencia', ids: ['ligas', 'ediciones', 'categorias'] },
  { label: 'Inscripción', ids: ['inscripciones', 'refuerzos'] },
  { label: 'Club', ids: ['equipos', 'jugadores'] },
  { label: 'Fixture', ids: ['grupos', 'fases', 'clasificacion', 'calendario', 'horarios'] },
  { label: 'Jornada', ids: ['resultados', 'goles', 'tabla', 'suspensiones-jugador', 'sanciones-equipo'] },
  { label: 'Administración', ids: [{ label: 'General', ids: ['canchas', 'arbitros'] }, { label: 'Disciplina', ids: ['sanciones-jugador', 'catalogo-tarjetas', 'suspensiones'] }, { label: 'Criterio de desempate', ids: ['desempate-goleadores', 'desempate-equipos'] }, { label: 'Publicaciones', ids: ['publicaciones', 'tiktok-videos'] }] },
  { label: 'Suscripción', ids: ['planes-suscripcion', 'validar-suscripciones', 'reporte-pagos', 'pago-suscripcion'] },
  { label: 'Seguridad', ids: ['usuarios', 'usuarios-liga', 'menu-roles', 'funcionalidades-roles', 'asignar-segundo-factor', 'cambio-clave', 'segundo-factor'] },
]

const ACCESOS_INICIALES: SectionId[] = ['resultados', 'horarios', 'tabla', 'goles', 'calendario']

function claveUso(usuario: string) {
  return `away-menu-uso:${usuario}`
}

function leerUso(usuario: string) {
  try {
    const texto = localStorage.getItem(claveUso(usuario))
    if (!texto) return {}
    const valor = JSON.parse(texto) as Record<string, unknown>
    const uso: Partial<Record<SectionId, number>> = {}
    for (const seccion of sections) {
      const cantidad = valor[seccion.id]
      if (typeof cantidad === 'number' && cantidad > 0) {
        uso[seccion.id] = cantidad
      }
    }
    return uso
  } catch {
    return {}
  }
}

export function sumarUso(usuario: string, id: SectionId) {
  const uso = leerUso(usuario)
  uso[id] = (uso[id] ?? 0) + 1
  localStorage.setItem(claveUso(usuario), JSON.stringify(uso))
}

export function accesosUsados(usuario: string, permitida: (id: SectionId) => boolean) {
  const uso = leerUso(usuario)
  const visibles = sections.filter((item) => item.id !== 'inicio' && permitida(item.id))
  const ordenMenu = new Map(visibles.map((item, indice) => [item.id, indice]))
  const visitadas = visibles
    .filter((item) => (uso[item.id] ?? 0) > 0)
    .sort((izquierda, derecha) => {
      const diferencia = (uso[derecha.id] ?? 0) - (uso[izquierda.id] ?? 0)
      if (diferencia !== 0) return diferencia
      return (ordenMenu.get(izquierda.id) ?? 0) - (ordenMenu.get(derecha.id) ?? 0)
    })
  const elegidas = [...visitadas]
  for (const id of ACCESOS_INICIALES) {
    if (elegidas.length >= 5) break
    const item = visibles.find((seccion) => seccion.id === id)
    if (item && !elegidas.some((seccion) => seccion.id === item.id)) {
      elegidas.push(item)
    }
  }
  return elegidas.slice(0, 5)
}

export function opcionMaster(id: SectionId) {
  return id === 'usuarios' || id === 'planes-suscripcion' || id === 'validar-suscripciones' || id === 'reporte-pagos' || id === 'menu-roles' || id === 'funcionalidades-roles' || id === 'asignar-segundo-factor'
}
