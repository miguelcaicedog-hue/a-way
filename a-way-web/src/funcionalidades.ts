export type Funcionalidad = {
  codigo: string
  opcion: string
  categoria: string
  etiqueta: string
}

let master = false
let habilitadas = new Set<string>()

export function fijarFuncionalidades(esMaster: boolean, codigos?: string[]) {
  master = esMaster
  habilitadas = new Set(codigos ?? [])
}

export function puedeFuncionalidad(codigo: string) {
  return master || habilitadas.has(codigo)
}

function item(codigo: string, opcion: string, categoria: string, etiqueta: string): Funcionalidad {
  return { codigo, opcion, categoria, etiqueta }
}

function mantenimiento(opcion: string): Funcionalidad[] {
  return [
    item(`${opcion}:guardar`, opcion, 'Mantenimiento', 'Guardar'),
    item(`${opcion}:editar`, opcion, 'Mantenimiento', 'Editar'),
    item(`${opcion}:inactivar`, opcion, 'Mantenimiento', 'Inactivar'),
  ]
}

function cargaInscripcion(opcion: string): Funcionalidad[] {
  return [
    item(`${opcion}:cargar`, opcion, 'Carga', 'Cargar archivo'),
    item(`${opcion}:inactivar-archivo`, opcion, 'Carga', 'Inactivar archivo'),
    item(`${opcion}:procesar`, opcion, 'Proceso', 'Procesar'),
    item(`${opcion}:procesar-forzado`, opcion, 'Proceso', 'Procesar de todas formas'),
    item(`${opcion}:editar-jugador`, opcion, 'Modal', 'Editar jugador'),
    item(`${opcion}:guardar-jugador`, opcion, 'Modal', 'Guardar jugador'),
  ]
}

export const FUNCIONALIDADES: Funcionalidad[] = [
  ...mantenimiento('planes-suscripcion'),
  item('validar-suscripciones:recibo', 'validar-suscripciones', 'Modal', 'Ver recibo'),
  item('validar-suscripciones:detalle', 'validar-suscripciones', 'Modal', 'Ver detalle'),
  item('validar-suscripciones:validar', 'validar-suscripciones', 'Proceso', 'Validado'),
  item('validar-suscripciones:rechazar', 'validar-suscripciones', 'Proceso', 'Rechazar'),
  item('validar-suscripciones:ampliar', 'validar-suscripciones', 'Proceso', 'Ampliar vigencia'),
  item('validar-suscripciones:registrar-pago', 'validar-suscripciones', 'Proceso', 'Registrar pago'),
  item('validar-suscripciones:inactivar', 'validar-suscripciones', 'Mantenimiento', 'Inactivar suscripción'),
  item('validar-suscripciones:activar', 'validar-suscripciones', 'Mantenimiento', 'Activar'),
  item('pago-suscripcion:pagar', 'pago-suscripcion', 'Proceso', 'Pagar'),
  item('pago-suscripcion:reemplazar', 'pago-suscripcion', 'Proceso', 'Reemplazar recibo'),
  item('usuarios-liga:guardar', 'usuarios-liga', 'Mantenimiento', 'Guardar'),
  item('usuarios-liga:reenviar', 'usuarios-liga', 'Proceso', 'Reenviar token'),
  item('usuarios-liga:eliminar', 'usuarios-liga', 'Mantenimiento', 'Eliminar invitación'),
  ...mantenimiento('ligas'),
  item('ligas:tiktok-conectar', 'ligas', 'TikTok', 'Conectar/Cambiar cuenta'),
  item('ligas:tiktok-desconectar', 'ligas', 'TikTok', 'Desconectar'),
  ...mantenimiento('ediciones'),
  ...mantenimiento('categorias'),
  ...cargaInscripcion('inscripciones'),
  ...cargaInscripcion('refuerzos'),
  ...mantenimiento('equipos'),
  item('jugadores:inscribir', 'jugadores', 'Mantenimiento', 'Inscribir'),
  item('jugadores:guardar', 'jugadores', 'Mantenimiento', 'Guardar'),
  item('jugadores:editar', 'jugadores', 'Mantenimiento', 'Editar'),
  item('jugadores:inactivar', 'jugadores', 'Mantenimiento', 'Inactivar'),
  item('jugadores:girar', 'jugadores', 'Mantenimiento', 'Girar'),
  item('jugadores:reporte-pdf', 'jugadores', 'Reportes', 'JUGADORES POR EQUIPO'),
  item('grupos:crear', 'grupos', 'Proceso', 'Crear grupos'),
  item('grupos:agregar', 'grupos', 'Proceso', 'Agregar grupo'),
  item('grupos:asignar', 'grupos', 'Proceso', 'Asignar equipos'),
  item('grupos:inactivar', 'grupos', 'Mantenimiento', 'Inactivar'),
  item('fases:crear', 'fases', 'Proceso', 'Crear fases'),
  item('fases:inactivar', 'fases', 'Proceso', 'Inactivar fases'),
  item('clasificacion:descargar-cuadro', 'clasificacion', 'Reportes', 'DESCARGAR CUADRO'),
  item('calendario:pdf', 'calendario', 'Reportes', 'Descargar PDF'),
  item('calendario:generar', 'calendario', 'Proceso', 'Generar calendario'),
  item('calendario:cargar', 'calendario', 'Proceso', 'Cargar calendario predefinido'),
  item('calendario:inactivar', 'calendario', 'Proceso', 'Inactivar calendario'),
  item('horarios:descargar-imagen', 'horarios', 'Reportes', 'Descargar imagen'),
  item('horarios:pdf-hora', 'horarios', 'Reportes', 'Descargar PDF ordenado por hora'),
  item('horarios:pdf-jornada', 'horarios', 'Reportes', 'Descargar PDF ordenado por jornada'),
  item('horarios:asignar-dia', 'horarios', 'Asignación', 'Asignar horarios del día'),
  item('horarios:eliminar-partidos', 'horarios', 'Asignación', 'ELIMINAR PARTIDOS'),
  item('horarios:quitar', 'horarios', 'Asignación', 'Quitar'),
  item('horarios:guardar', 'horarios', 'Asignación', 'Guardar'),
  item('resultados:descargar-imagen', 'resultados', 'Reportes', 'DESCARGAR RESULTADOS'),
  item('resultados:amonestados', 'resultados', 'Reportes', 'AMONESTADOS Y SUSPENDIDOS'),
  item('resultados:cobros-vista', 'resultados', 'Reportes', 'COBROS vista previa'),
  item('resultados:cobros-pdf', 'resultados', 'Reportes', 'COBROS PDF'),
  item('resultados:pago-vista', 'resultados', 'Reportes', 'PAGO ÁRBITROS vista previa'),
  item('resultados:pago-pdf', 'resultados', 'Reportes', 'PAGO ÁRBITROS PDF'),
  item('resultados:guardar-marcador', 'resultados', 'Jornada', 'Guardar marcador'),
  item('resultados:detalle', 'resultados', 'Modal', 'Detalle del partido'),
  item('resultados:grabar-detalle', 'resultados', 'Modal', 'Grabar detalle'),
  item('resultados:cobro', 'resultados', 'Modal', 'Cobro del partido'),
  item('resultados:grabar-cobro', 'resultados', 'Modal', 'Grabar cobro'),
  item('resultados:penales', 'resultados', 'Modal', 'Resultado por penales'),
  item('resultados:grabar-penales', 'resultados', 'Modal', 'Grabar penales'),
  item('resultados:cerrar-jornada', 'resultados', 'Jornada', 'Cerrar jornada'),
  item('resultados:abrir-jornada', 'resultados', 'Jornada', 'Abrir jornada'),
  item('goles:descargar-imagen', 'goles', 'Reportes', 'Descargar imagen'),
  item('goles:pdf-resumen', 'goles', 'Reportes', 'Descargar resumen'),
  item('goles:pdf-detalle', 'goles', 'Reportes', 'Descargar detalle'),
  item('suspensiones-jugador:agregar', 'suspensiones-jugador', 'Modal', 'Agregar'),
  item('suspensiones-jugador:quitar', 'suspensiones-jugador', 'Modal', 'Quitar'),
  item('sanciones-equipo:agregar', 'sanciones-equipo', 'Modal', 'Agregar'),
  item('sanciones-equipo:quitar', 'sanciones-equipo', 'Modal', 'Quitar'),
  ...mantenimiento('canchas'),
  ...mantenimiento('arbitros'),
  ...mantenimiento('sanciones-jugador'),
  ...mantenimiento('catalogo-tarjetas'),
  item('suspensiones:guardar', 'suspensiones', 'Mantenimiento', 'Guardar'),
  item('desempate-goleadores:subir', 'desempate-goleadores', 'Orden', 'Subir'),
  item('desempate-goleadores:bajar', 'desempate-goleadores', 'Orden', 'Bajar'),
  item('desempate-equipos:subir', 'desempate-equipos', 'Orden', 'Subir'),
  item('desempate-equipos:bajar', 'desempate-equipos', 'Orden', 'Bajar'),
  item('publicaciones:guardar', 'publicaciones', 'Mantenimiento', 'Guardar formato'),
  item('publicaciones:png', 'publicaciones', 'Reportes', 'Descargar PNG'),
  item('tiktok-videos:iniciar-sesion', 'tiktok-videos', 'TikTok', 'Iniciar sesión'),
  item('tiktok-videos:cambiar-cuenta', 'tiktok-videos', 'TikTok', 'Cambiar cuenta'),
  item('tiktok-videos:crear-carga', 'tiktok-videos', 'Carga', 'Crear nueva carga'),
  item('tiktok-videos:guardar-carga', 'tiktok-videos', 'Carga', 'Guardar carga'),
  item('tiktok-videos:eliminar-carga', 'tiktok-videos', 'Carga', 'Eliminar carga'),
  item('tiktok-videos:actualizar-estados', 'tiktok-videos', 'Proceso', 'Actualizar estados'),
  item('tiktok-videos:escanear', 'tiktok-videos', 'Proceso', 'Escanear'),
  item('tiktok-videos:enviar', 'tiktok-videos', 'Proceso', 'Enviar a borradores'),
  item('tiktok-videos:marcar-publicado', 'tiktok-videos', 'Proceso', 'Marcar publicado'),
  item('tiktok-videos:pausar', 'tiktok-videos', 'Proceso', 'Pausar'),
  item('tiktok-videos:reanudar', 'tiktok-videos', 'Proceso', 'Reanudar'),
  item('tiktok-videos:cancelar-envio', 'tiktok-videos', 'Proceso', 'Cancelar envío'),
  item('tiktok-videos:eliminar-video', 'tiktok-videos', 'Mantenimiento', 'Eliminar video'),
  item('segundo-factor:activar', 'segundo-factor', 'Mantenimiento', 'Activar'),
  item('segundo-factor:confirmar', 'segundo-factor', 'Mantenimiento', 'Confirmar'),
  item('segundo-factor:desactivar', 'segundo-factor', 'Mantenimiento', 'Desactivar'),
  item('segundo-factor:regenerar-codigos', 'segundo-factor', 'Mantenimiento', 'Regenerar códigos'),
  item('cambio-clave:guardar', 'cambio-clave', 'Mantenimiento', 'Guardar'),
  item('inicio:cambiar-foto', 'inicio', 'Cabecera', 'Cambiar foto'),
]

export const CATEGORIAS = [
  'Mantenimiento',
  'Reportes',
  'Modal',
  'Proceso',
  'Carga',
  'Asignación',
  'Jornada',
  'Orden',
  'TikTok',
  'Cabecera',
] as const

export function funcionalidadesDe(opcion: string) {
  return FUNCIONALIDADES.filter((item) => item.opcion === opcion)
}

export function categoriasDe(opcion: string) {
  const presentes = new Set(funcionalidadesDe(opcion).map((item) => item.categoria))
  return CATEGORIAS.filter((categoria) => presentes.has(categoria))
}
