import { fetchAutorizado } from './api'

export const MARCO_ANCHO = 1024
export const MARCO_ALTO = 818

const MESES = [
  'ENERO', 'FEBRERO', 'MARZO', 'ABRIL', 'MAYO', 'JUNIO',
  'JULIO', 'AGOSTO', 'SEPTIEMBRE', 'OCTUBRE', 'NOVIEMBRE', 'DICIEMBRE',
]

export type TablaEstilo = {
  tipo: string
  tablaX: number
  tablaY: number
  tablaAncho: number
  bordeGrosor: number
  bordeColor: string
  cabeceraAlto: number
  cabeceraFondo: string
  cabeceraColor: string
  cabeceraTamano: number
  filaAlto: number
  filaFondo: string
  filaColor: string
  filaTamano: number
  numeroColor: string
  numeroTamano: number
  destacadaFondo: string
  columnasTabla: string
  titulo: string
  tituloX: number
  tituloY: number
  tituloTamano: number
  subtituloX: number
  subtituloY: number
  subtituloTamano: number
  fechaX: number
  fechaY: number
  fechaTamano: number
  lugarY: number
  lugarTamano: number
  agruparPrimeraColumna: boolean
  grupoFamilia: string
  grupoTamano: number
  grupoAlto: number
  grupoFondo: string
  grupoColor: string
  ajustarAnchoTexto: boolean
  fondoPublicacion: string
}

export type Formato = {
  id: string
  leagueId: string
  leagueName: string
  imagenPlantilla: string
  hasLogo: boolean
  nombreLugar: string
  descripcion: string
  logoX: number
  logoY: number
  logoAncho: number
  logoAlto: number
  logoHabilitado: boolean
  tituloHabilitado: boolean
  subtituloHabilitado: boolean
  lugarHabilitado: boolean
  fechaHabilitado: boolean
  mostrarGrupo: boolean
  mostrarCategoria: boolean
  colorDescripcionGrupo: string
  colorDescripcionCategoria: string
  familiaCategoriaGrupo: string
  tamanoCategoriaGrupo: number
  colorCategoriaGrupo: string
  negritaCategoriaGrupo: boolean
  cursivaCategoriaGrupo: boolean
  xCategoriaGrupo: number
  yCategoriaGrupo: number
  tituloNegrita: boolean
  tituloCursiva: boolean
  tituloFamilia: string
  tituloColorInicio: string
  tituloColorFin: string
  tituloContornoColor: string
  tituloContornoGrosor: number
  tituloSombra: boolean
  subtituloNegrita: boolean
  subtituloCursiva: boolean
  subtituloFamilia: string
  subtituloColor: string
  lugarCursiva: boolean
  lugarFamilia: string
  lugarColor: string
  lugarRayaAncho: number
  lugarRayaGrosor: number
  fechaAncho: number
  fechaAlto: number
  fechaRadio: number
  fechaBordeGrosor: number
  fechaBordeColor: string
  fechaNegrita: boolean
  fechaFamilia: string
  fechaColor: string
  fechaIconoTamano: number
  tablas: TablaEstilo[]
}

export type ColumnaImagen = {
  titulo: string
  destacada: boolean
  numero: boolean
  flex: number
}

export type FilaImagen = {
  valores: string[]
}

export type LlaveImagen = {
  id: string
  local: string | null
  visita: string | null
  localEquipo: boolean
  visitaEquipo: boolean
  golesLocal: number | null
  golesVisita: number | null
  localConfigurado: boolean
  visitaConfigurado: boolean
}

export type RondaImagen = {
  nombre: string
  orden: number
  lado: 'IZQUIERDA' | 'DERECHA' | 'CENTRO'
  llaves: LlaveImagen[]
}

export type CuadroImagen = {
  fecha: string
  rondas: RondaImagen[]
}

export function fechaLarga(iso: string | null) {
  if (!iso || !/^\d{4}-\d{2}-\d{2}/.test(iso)) {
    return 'FECHA:'
  }
  const [, mes, dia] = iso.slice(0, 10).split('-')
  return `FECHA: ${Number(dia)} DE ${MESES[Number(mes) - 1]}`
}

async function cargar(url: string) {
  try {
    const respuesta = url.startsWith('/api/')
      ? await fetchAutorizado(url, { credentials: 'include' })
      : await fetch(url, { credentials: 'include' })
    if (!respuesta.ok) {
      return null
    }
    return await createImageBitmap(await respuesta.blob())
  } catch {
    return null
  }
}

function fuente(tamano: number, familia: string, negrita: boolean, cursiva: boolean) {
  const peso = negrita ? 700 : 400
  const estilo = cursiva ? 'italic' : 'normal'
  return `${estilo} ${peso} ${Math.round(tamano)}px "${familia}"`
}

function dibujarCalendario(ctx: CanvasRenderingContext2D, x: number, y: number, tamano: number, color: string) {
  ctx.save()
  ctx.translate(x, y)
  ctx.scale(tamano / 24, tamano / 24)
  ctx.strokeStyle = color
  ctx.fillStyle = color
  ctx.lineWidth = 1.7
  ctx.lineCap = 'round'
  ctx.lineJoin = 'round'
  ctx.beginPath()
  ctx.roundRect(3.5, 6, 17, 14.5, 2.4)
  ctx.moveTo(3.5, 10.4)
  ctx.lineTo(20.5, 10.4)
  ctx.stroke()
  ctx.beginPath()
  ctx.arc(8.6, 6, 1.8, Math.PI, 0)
  ctx.arc(15.4, 6, 1.8, Math.PI, 0)
  ctx.stroke()
  for (const marca of [7.4, 12, 16.6]) {
    ctx.beginPath()
    ctx.arc(marca, 14.7, 1.05, 0, Math.PI * 2)
    ctx.fill()
  }
  ctx.restore()
}

function recortar(ctx: CanvasRenderingContext2D, texto: string, ancho: number) {
  if (ctx.measureText(texto).width <= ancho) {
    return texto
  }
  let corte = texto
  while (corte.length > 1 && ctx.measureText(`${corte}…`).width > ancho) {
    corte = corte.slice(0, -1)
  }
  return `${corte}…`
}

function anchoDeCabecera(
  ctx: CanvasRenderingContext2D,
  tabla: TablaEstilo,
  columna: ColumnaImagen,
  px: (valor: number) => number,
) {
  ctx.font = fuente(px(tabla.cabeceraTamano), 'Arial', true, false)
  return ctx.measureText(columna.titulo).width + px(14)
}

function anchosDeColumnas(
  ctx: CanvasRenderingContext2D,
  tabla: TablaEstilo,
  columnas: ColumnaImagen[],
  filas: FilaImagen[],
  anchoTabla: number,
  altoFila: number,
  px: (valor: number) => number,
) {
  const fija = (columna: ColumnaImagen) => columna.titulo === 'POS' ? anchoDeCabecera(ctx, tabla, columna, px) : 0
  if (!tabla.ajustarAnchoTexto) {
    const fijas = columnas.map(fija)
    const ocupado = fijas.reduce((suma, item) => suma + item, 0)
    const flex = columnas.reduce((suma, columna, indice) => suma + (fijas[indice] ? 0 : columna.flex), 0) || 1
    const resto = Math.max(0, anchoTabla - ocupado)
    return columnas.map((columna, indice) => fijas[indice] || (resto * columna.flex) / flex)
  }
  const holgura = px(20)
  const anchos = columnas.map((columna, indice) => {
    const cabecera = fija(columna)
    if (cabecera) return cabecera
    ctx.font = fuente(px(tabla.cabeceraTamano), 'Arial', true, false)
    let maximo = ctx.measureText(columna.titulo).width
    const tamano = Math.min(columna.numero ? px(tabla.numeroTamano) : px(tabla.filaTamano), altoFila * 0.72)
    ctx.font = fuente(tamano, 'Arial', Boolean(columna.numero), false)
    filas.forEach((fila) => {
      maximo = Math.max(maximo, ctx.measureText(fila.valores[indice] ?? '').width)
    })
    return Math.max(px(28), maximo + holgura)
  })
  const total = anchos.reduce((suma, item) => suma + item, 0)
  if (total > anchoTabla && total > 0) {
    const factor = anchoTabla / total
    return anchos.map((item) => item * factor)
  }
  return anchos
}

export async function dibujarPublicacion(
  canvas: HTMLCanvasElement,
  formato: Formato,
  tipo: string,
  titulo: string,
  fechaIso: string | null,
  columnas: ColumnaImagen[],
  filas: FilaImagen[],
  vigente: () => boolean = () => true,
  nombreCategoria = '',
  nombreGrupo = '',
  cuadro?: CuadroImagen,
) {
  const tabla = formato.tablas.find((item) => item.tipo === tipo)
  if (!tabla) {
    throw new Error('Falta el estilo de la tabla')
  }
  const archivoFondo = (tabla.fondoPublicacion || '').trim() || formato.imagenPlantilla
  const fondo = await cargar(`/plantillas/${archivoFondo}`)
  if (!vigente()) return
  if (!fondo) {
    throw new Error('No se encontró el fondo de la publicación')
  }
  const logo = formato.hasLogo ? await cargar(`/api/leagues/${formato.leagueId}/logo`) : null
  if (!vigente()) return

  canvas.width = fondo.width
  canvas.height = fondo.height
  const ctx = canvas.getContext('2d')
  if (!ctx) {
    throw new Error('No se pudo preparar la imagen')
  }
  const sx = canvas.width / MARCO_ANCHO
  const sy = canvas.height / MARCO_ALTO
  const px = (valor: number) => valor * sx
  const py = (valor: number) => valor * sy

  ctx.drawImage(fondo, 0, 0)
  if (formato.logoHabilitado !== false && logo) {
    ctx.drawImage(logo, px(formato.logoX), py(formato.logoY), px(formato.logoAncho), py(formato.logoAlto))
  }

  if (formato.tituloHabilitado !== false) {
    const tituloTamano = px(tabla.tituloTamano)
    ctx.font = fuente(tituloTamano, formato.tituloFamilia, formato.tituloNegrita, formato.tituloCursiva)
    ctx.textAlign = 'left'
    ctx.textBaseline = 'alphabetic'
    const tituloX = px(tabla.tituloX)
    const tituloBase = py(tabla.tituloY) + tituloTamano * 0.85
    ctx.lineJoin = 'round'
    ctx.miterLimit = 2
    ctx.lineWidth = px(formato.tituloContornoGrosor)
    ctx.strokeStyle = formato.tituloContornoColor
    if (formato.tituloSombra) {
      ctx.shadowColor = 'rgba(0, 0, 0, 0.45)'
      ctx.shadowBlur = px(4)
      ctx.shadowOffsetX = px(2)
      ctx.shadowOffsetY = px(2)
    }
    if (formato.tituloContornoGrosor > 0) {
      ctx.strokeText(titulo, tituloX, tituloBase)
    }
    ctx.shadowColor = 'transparent'
    const degradado = ctx.createLinearGradient(tituloX, tituloBase - tituloTamano, tituloX, tituloBase)
    degradado.addColorStop(0, formato.tituloColorInicio)
    degradado.addColorStop(1, formato.tituloColorFin)
    ctx.fillStyle = degradado
    ctx.fillText(titulo, tituloX, tituloBase)
  }

  const descripcion = formato.descripcion.trim()
  if (formato.subtituloHabilitado !== false && descripcion) {
    const subtituloTamano = px(tabla.subtituloTamano)
    ctx.font = fuente(subtituloTamano, formato.subtituloFamilia, formato.subtituloNegrita, formato.subtituloCursiva)
    ctx.fillStyle = formato.subtituloColor
    ctx.fillText(descripcion, px(tabla.subtituloX), py(tabla.subtituloY) + subtituloTamano * 0.85)
  }

  const lugar = formato.nombreLugar.trim()
  if (formato.lugarHabilitado !== false && lugar) {
    const lugarTamano = px(tabla.lugarTamano)
    ctx.font = fuente(lugarTamano, formato.lugarFamilia, false, formato.lugarCursiva)
    ctx.fillStyle = formato.lugarColor
    ctx.textAlign = 'center'
    const centro = canvas.width / 2
    const lugarBase = py(tabla.lugarY) + lugarTamano * 0.85
    ctx.fillText(lugar, centro, lugarBase)
    const mitad = ctx.measureText(lugar).width / 2
    const separacion = px(16)
    const raya = px(formato.lugarRayaAncho)
    ctx.strokeStyle = formato.lugarColor
    ctx.lineWidth = Math.max(1, px(formato.lugarRayaGrosor))
    ctx.beginPath()
    ctx.moveTo(centro - mitad - separacion - raya, lugarBase - lugarTamano * 0.3)
    ctx.lineTo(centro - mitad - separacion, lugarBase - lugarTamano * 0.3)
    ctx.moveTo(centro + mitad + separacion, lugarBase - lugarTamano * 0.3)
    ctx.lineTo(centro + mitad + separacion + raya, lugarBase - lugarTamano * 0.3)
    ctx.stroke()
    ctx.textAlign = 'left'
  }

  if (formato.fechaHabilitado !== false) {
    const fechaX = px(tabla.fechaX)
    const fechaY = py(tabla.fechaY)
    const fechaAncho = px(formato.fechaAncho)
    const fechaAlto = py(formato.fechaAlto)
    ctx.beginPath()
    ctx.roundRect(fechaX, fechaY, fechaAncho, fechaAlto, px(formato.fechaRadio))
    ctx.lineWidth = Math.max(1, px(formato.fechaBordeGrosor))
    ctx.strokeStyle = formato.fechaBordeColor
    ctx.stroke()
    const iconoTamano = px(formato.fechaIconoTamano)
    dibujarCalendario(
      ctx,
      fechaX + px(16),
      fechaY + (fechaAlto - iconoTamano) / 2,
      iconoTamano,
      formato.fechaColor,
    )
    const fechaTamano = px(tabla.fechaTamano)
    ctx.font = fuente(fechaTamano, formato.fechaFamilia, formato.fechaNegrita, false)
    ctx.fillStyle = formato.fechaColor
    ctx.textAlign = 'center'
    ctx.fillText(fechaLarga(fechaIso), fechaX + fechaAncho / 2 + iconoTamano / 4, fechaY + fechaAlto / 2 + fechaTamano * 0.35)
    ctx.textAlign = 'left'
  }

  if (cuadro) {
    dibujarCuadro(ctx, formato, tabla, cuadro, px, py)
    return
  }
  if (columnas.length === 0) {
    return
  }
  const izquierda = px(tabla.tablaX)
  const arriba = py(tabla.tablaY)
  const ancho = px(tabla.tablaAncho)
  const disponible = canvas.height - arriba - py(16)
  const altoCabecera = py(tabla.cabeceraAlto)
  let altoFila = py(tabla.filaAlto)
  const minimo = py(22)
  const fijoSuperior = altoCabecera
  if (filas.length > 0 && fijoSuperior + filas.length * altoFila > disponible) {
    altoFila = Math.max(minimo, (disponible - fijoSuperior) / filas.length)
  }
  const cupo = Math.max(0, Math.floor((disponible - fijoSuperior) / Math.max(altoFila, 1)))
  const visibles = filas.slice(0, cupo)
  const alto = fijoSuperior + visibles.length * altoFila
  const anchos = anchosDeColumnas(ctx, tabla, columnas, visibles, ancho, altoFila, px)
  const anchoTabla = anchos.reduce((suma, item) => suma + item, 0)
  const cabeceraY = arriba

  ctx.textBaseline = 'middle'
  ctx.lineWidth = Math.max(1, px(tabla.bordeGrosor))
  ctx.strokeStyle = tabla.bordeColor
  ctx.font = fuente(px(tabla.cabeceraTamano), 'Arial', true, false)

  let cursor = izquierda
  columnas.forEach((columna, indice) => {
    ctx.fillStyle = tabla.cabeceraFondo
    ctx.fillRect(cursor, cabeceraY, anchos[indice], altoCabecera)
    ctx.fillStyle = tabla.cabeceraColor
    ctx.textAlign = 'center'
    ctx.fillText(recortar(ctx, columna.titulo, anchos[indice] - px(8)), cursor + anchos[indice] / 2, cabeceraY + altoCabecera / 2)
    cursor += anchos[indice]
  })

  const agrupar = tabla.agruparPrimeraColumna && columnas.length > 0
  visibles.forEach((fila, indiceFila) => {
    const filaY = cabeceraY + altoCabecera + indiceFila * altoFila
    let x = izquierda
    fila.valores.forEach((valor, indice) => {
      const columna = columnas[indice]
      const inicioGrupo = indice === 0 && agrupar && (indiceFila === 0 || visibles[indiceFila - 1].valores[0] !== valor)
      const sigueGrupo = indice === 0 && agrupar && indiceFila > 0 && visibles[indiceFila - 1].valores[0] === valor
      if (sigueGrupo) {
        x += anchos[indice]
        return
      }
      let altoCelda = altoFila
      const agrupada = inicioGrupo
      if (agrupada) {
        let span = 1
        while (indiceFila + span < visibles.length && visibles[indiceFila + span].valores[0] === valor) span += 1
        altoCelda = Math.max(altoFila * span, py(tabla.grupoAlto || tabla.filaAlto))
      }
      ctx.fillStyle = agrupada ? (tabla.grupoFondo || tabla.filaFondo) : columna.destacada ? tabla.destacadaFondo : tabla.filaFondo
      ctx.fillRect(x, filaY, anchos[indice], altoCelda)
      const tamano = agrupada
        ? px(tabla.grupoTamano || tabla.filaTamano)
        : columna.numero ? px(tabla.numeroTamano) : px(tabla.filaTamano)
      ctx.font = fuente(Math.min(tamano, altoCelda * 0.72), agrupada ? (tabla.grupoFamilia || 'Arial') : 'Arial', columna.numero, false)
      ctx.fillStyle = agrupada ? (tabla.grupoColor || tabla.filaColor) : columna.numero ? tabla.numeroColor : tabla.filaColor
      const centrada = agrupada || columna.numero || columna.destacada || (tipo === 'POSICIONES' && columna.titulo !== 'EQUIPO')
      ctx.textAlign = centrada ? 'center' : 'left'
      ctx.textBaseline = 'middle'
      const texto = recortar(ctx, valor, anchos[indice] - px(16))
      const textoX = centrada ? x + anchos[indice] / 2 : x + px(10)
      ctx.fillText(texto, textoX, filaY + altoCelda / 2)
      x += anchos[indice]
    })
  })

  ctx.beginPath()
  ctx.rect(izquierda, arriba, anchoTabla, alto)
  for (let indice = 1; indice < columnas.length; indice += 1) {
    const x = izquierda + anchos.slice(0, indice).reduce((suma, item) => suma + item, 0)
    ctx.moveTo(x, cabeceraY)
    ctx.lineTo(x, arriba + alto)
  }
  ctx.moveTo(izquierda, cabeceraY + altoCabecera)
  ctx.lineTo(izquierda + anchoTabla, cabeceraY + altoCabecera)
  for (let indice = 1; indice <= visibles.length; indice += 1) {
    const y = cabeceraY + altoCabecera + indice * altoFila
    const cortaPrimera = agrupar && indice < visibles.length && visibles[indice].valores[0] === visibles[indice - 1].valores[0]
    ctx.moveTo(cortaPrimera ? izquierda + anchos[0] : izquierda, y)
    ctx.lineTo(izquierda + anchoTabla, y)
  }
  ctx.stroke()
  dibujarPastillaCategoriaGrupo(ctx, formato, nombreCategoria, nombreGrupo, px, py)
  ctx.textAlign = 'left'
  ctx.textBaseline = 'alphabetic'
}

type SegmentoPastilla = { texto: string; color: string }

function dibujarPastillaCategoriaGrupo(
  ctx: CanvasRenderingContext2D,
  formato: Formato,
  nombreCategoria: string,
  nombreGrupo: string,
  px: (valor: number) => number,
  py: (valor: number) => number,
) {
  const colorTexto = formato.colorCategoriaGrupo || '#FFFFFF'
  const segmentos: SegmentoPastilla[] = []
  const conCategoria = Boolean(formato.mostrarCategoria && nombreCategoria.trim())
  const conGrupo = Boolean(formato.mostrarGrupo && nombreGrupo.trim())
  if (conCategoria) {
    segmentos.push({ texto: 'CATEGORÍA ', color: colorTexto })
    segmentos.push({ texto: nombreCategoria.trim().toLocaleUpperCase('es'), color: formato.colorDescripcionCategoria || '#FFFFFF' })
  }
  if (conCategoria && conGrupo) {
    segmentos.push({ texto: ' - ', color: colorTexto })
  }
  if (conGrupo) {
    segmentos.push({ texto: 'GRUPO ', color: colorTexto })
    segmentos.push({ texto: nombreGrupo.trim().toLocaleUpperCase('es'), color: formato.colorDescripcionGrupo || '#FFFFFF' })
  }
  if (segmentos.length === 0) {
    return
  }

  const familia = formato.familiaCategoriaGrupo || 'Arial Black'
  const negrita = formato.negritaCategoriaGrupo !== false
  const cursiva = formato.cursivaCategoriaGrupo !== false
  let tamano = px(formato.tamanoCategoriaGrupo || 28)
  const minimo = px(9)
  const centroX = px(formato.xCategoriaGrupo ?? 512)
  const arriba = py(formato.yCategoriaGrupo ?? 188)
  const limite = ctx.canvas.width - px(16)

  const medir = () => {
    ctx.font = fuente(tamano, familia, negrita, cursiva)
    const anchoTexto = segmentos.reduce((suma, item) => suma + ctx.measureText(item.texto).width, 0)
    const alto = Math.max(py(52), tamano * 1.85)
    const margen = alto * 0.48
    const chevronAncho = alto * 0.5
    const chevronGrosor = alto * 0.24
    const separacion = alto * 0.06
    const hueco = alto * 0.08
    const anchoPastilla = anchoTexto + margen * 2
    const anchoChevrones = chevronAncho * 2 + separacion
    const anchoTotal = anchoPastilla + (anchoChevrones + hueco) * 2
    return { anchoTexto, alto, margen, chevronAncho, chevronGrosor, separacion, hueco, anchoPastilla, anchoTotal }
  }

  let medida = medir()
  while (tamano > minimo && medida.anchoTotal > limite) {
    tamano -= 1
    medida = medir()
  }

  const xPastilla = centroX - medida.anchoPastilla / 2
  const centroY = arriba + medida.alto / 2
  ctx.save()
  ctx.beginPath()
  ctx.roundRect(xPastilla, arriba, medida.anchoPastilla, medida.alto, medida.alto / 2)
  const fondo = ctx.createLinearGradient(0, arriba, 0, arriba + medida.alto)
  fondo.addColorStop(0, '#0A1C3A')
  fondo.addColorStop(1, '#040B18')
  ctx.fillStyle = fondo
  ctx.fill()
  ctx.shadowColor = 'rgba(70, 210, 255, 0.95)'
  ctx.shadowBlur = px(10)
  ctx.strokeStyle = '#4AD4FF'
  ctx.lineWidth = Math.max(2, px(3))
  ctx.stroke()
  ctx.shadowBlur = 0
  ctx.strokeStyle = '#E8FBFF'
  ctx.lineWidth = Math.max(1, px(1.2))
  ctx.stroke()

  ctx.font = fuente(tamano, familia, negrita, cursiva)
  ctx.textAlign = 'left'
  ctx.textBaseline = 'middle'
  let cursorTexto = xPastilla + medida.margen
  segmentos.forEach((item) => {
    ctx.fillStyle = item.color
    ctx.fillText(item.texto, cursorTexto, centroY + tamano * 0.04)
    cursorTexto += ctx.measureText(item.texto).width
  })

  const altoChevron = medida.alto * 0.92
  dibujarParChevrones(
    ctx,
    xPastilla - medida.hueco,
    centroY,
    altoChevron,
    medida.chevronAncho,
    medida.chevronGrosor,
    medida.separacion,
    -1,
  )
  dibujarParChevrones(
    ctx,
    xPastilla + medida.anchoPastilla + medida.hueco,
    centroY,
    altoChevron,
    medida.chevronAncho,
    medida.chevronGrosor,
    medida.separacion,
    1,
  )
  ctx.restore()
}

function dibujarParChevrones(
  ctx: CanvasRenderingContext2D,
  borde: number,
  centroY: number,
  alto: number,
  ancho: number,
  grosor: number,
  separacion: number,
  direccion: -1 | 1,
) {
  const colores = ['#F7FDFF', '#7FE7FF']
  ctx.save()
  ctx.shadowColor = 'rgba(90, 220, 255, 0.95)'
  ctx.shadowBlur = alto * 0.22
  for (let indice = 0; indice < 2; indice += 1) {
    const punta = borde + direccion * (ancho + indice * (ancho * 0.72 + separacion))
    dibujarChevron(ctx, punta, centroY, alto, ancho, grosor, direccion, colores[indice])
  }
  ctx.restore()
}

function dibujarChevron(
  ctx: CanvasRenderingContext2D,
  puntaX: number,
  centroY: number,
  alto: number,
  ancho: number,
  grosor: number,
  direccion: -1 | 1,
  color: string,
) {
  const atras = puntaX - direccion * ancho
  const mitad = alto / 2
  const corte = Math.min(grosor, ancho * 0.72)
  ctx.beginPath()
  ctx.moveTo(atras, centroY - mitad)
  ctx.lineTo(puntaX, centroY)
  ctx.lineTo(atras, centroY + mitad)
  ctx.lineTo(atras - direccion * corte, centroY + mitad - corte * 0.55)
  ctx.lineTo(puntaX - direccion * corte * 1.15, centroY)
  ctx.lineTo(atras - direccion * corte, centroY - mitad + corte * 0.55)
  ctx.closePath()
  const brillo = ctx.createLinearGradient(0, centroY - mitad, 0, centroY + mitad)
  brillo.addColorStop(0, '#FFFFFF')
  brillo.addColorStop(0.45, color)
  brillo.addColorStop(1, '#3EC8FF')
  ctx.fillStyle = brillo
  ctx.fill()
}

type CasilleroCuadro = {
  llave: LlaveImagen
  x: number
  y: number
  alto: number
  centro: number
  ronda: number
}

type ColumnaCuadro = {
  x: number
  lado: 'IZQUIERDA' | 'DERECHA' | 'CENTRO'
  rondas: { ronda: RondaImagen; tituloY: number }[]
  casilleros: CasilleroCuadro[]
  parejas: { casilleros: CasilleroCuadro[] }[]
}

function ranurasVisibles(llave: LlaveImagen) {
  const paseDirecto = llave.localConfigurado !== llave.visitaConfigurado
  const ranuras: { nombre: string | null; equipo: boolean; goles: number | null; gana: boolean }[] = []
  const hayMarcador = llave.golesLocal != null && llave.golesVisita != null
  if (!paseDirecto || llave.localConfigurado) {
    ranuras.push({
      nombre: llave.local,
      equipo: llave.localEquipo,
      goles: llave.golesLocal,
      gana: hayMarcador && llave.golesLocal! > llave.golesVisita!,
    })
  }
  if (!paseDirecto || llave.visitaConfigurado) {
    ranuras.push({
      nombre: llave.visita,
      equipo: llave.visitaEquipo,
      goles: llave.golesVisita,
      gana: hayMarcador && llave.golesVisita! > llave.golesLocal!,
    })
  }
  return ranuras
}

function dibujarCuadro(
  ctx: CanvasRenderingContext2D,
  formato: Formato,
  tabla: TablaEstilo,
  cuadro: CuadroImagen,
  px: (valor: number) => number,
  py: (valor: number) => number,
) {
  const rondas = cuadro.rondas ?? []
  ctx.save()
  ctx.shadowColor = 'transparent'
  ctx.textBaseline = 'middle'

  if (rondas.length === 0) {
    ctx.font = fuente(px(22), 'Arial', true, false)
    ctx.fillStyle = '#FFFFFF'
    ctx.textAlign = 'center'
    ctx.fillText('Esta categoría no tiene cruces de eliminación.', px(MARCO_ANCHO / 2), py(520))
    ctx.restore()
    return
  }

  let baseCabecera = 250
  if (formato.tituloHabilitado !== false) baseCabecera = Math.max(baseCabecera, tabla.tituloY + tabla.tituloTamano)
  if (formato.subtituloHabilitado !== false && formato.descripcion.trim()) {
    baseCabecera = Math.max(baseCabecera, tabla.subtituloY + tabla.subtituloTamano)
  }
  if (formato.lugarHabilitado !== false && formato.nombreLugar.trim()) {
    baseCabecera = Math.max(baseCabecera, tabla.lugarY + tabla.lugarTamano)
  }
  if (formato.fechaHabilitado !== false) {
    baseCabecera = Math.max(baseCabecera, tabla.fechaY + formato.fechaAlto)
  }
  const arriba = Math.min(Math.max(276, baseCabecera + 18), 620)
  const abajo = 790
  const margen = 22
  const anchoUtil = MARCO_ANCHO - margen * 2

  const izquierda = rondas.filter((ronda) => ronda.lado === 'IZQUIERDA').sort((a, b) => a.orden - b.orden)
  const derecha = rondas.filter((ronda) => ronda.lado === 'DERECHA').sort((a, b) => b.orden - a.orden)
  const centro = rondas.filter((ronda) => ronda.lado === 'CENTRO').sort((a, b) => a.orden - b.orden)

  const definiciones: { lado: ColumnaCuadro['lado']; rondas: RondaImagen[] }[] = [
    ...izquierda.map((ronda) => ({ lado: 'IZQUIERDA' as const, rondas: [ronda] })),
    ...(centro.length > 0 ? [{ lado: 'CENTRO' as const, rondas: centro }] : []),
    ...derecha.map((ronda) => ({ lado: 'DERECHA' as const, rondas: [ronda] })),
  ]
  const cantidad = Math.max(1, definiciones.length)
  const separacion = cantidad > 1 ? Math.min(34, (anchoUtil * 0.14) / (cantidad - 1)) : 0
  const anchoColumna = (anchoUtil - separacion * (cantidad - 1)) / cantidad

  const tituloAlto = 40
  const separacionBaseRanuras = 12
  const altoBaseRanura = 42
  const separacionEntreCruces = 34
  let escala = 1
  definiciones.forEach((definicion) => {
    const porRonda = (abajo - arriba - definicion.rondas.length * tituloAlto) / definicion.rondas.length
    definicion.rondas.forEach((ronda) => {
      const parejas = Math.max(1, Math.ceil(ronda.llaves.length / 2))
      const altoNecesario = ronda.llaves.reduce((maximo, llave) => {
        const ranuras = ranurasVisibles(llave).length
        return Math.max(maximo, ranuras * altoBaseRanura + (ranuras > 1 ? separacionBaseRanuras : 0))
      }, altoBaseRanura)
      const disponible = porRonda / (definicion.lado === 'CENTRO' ? ronda.llaves.length || 1 : parejas)
      if (altoNecesario + 14 > disponible) {
        escala = Math.min(escala, Math.max(0.45, (disponible - 10) / altoNecesario))
      }
    })
  })
  const altoRanura = altoBaseRanura * escala

  const altoDeLlave = (llave: LlaveImagen) => {
    const ranuras = ranurasVisibles(llave).length
    return ranuras * altoRanura + (ranuras > 1 ? separacionBaseRanuras * escala : 0)
  }

  const columnas: ColumnaCuadro[] = definiciones.map((definicion, indice) => {
    const x = margen + indice * (anchoColumna + separacion)
    const columna: ColumnaCuadro = { x, lado: definicion.lado, rondas: [], casilleros: [], parejas: [] }
    const altoSeccion = (abajo - arriba) / definicion.rondas.length
    definicion.rondas.forEach((ronda, indiceRonda) => {
      const inicio = arriba + indiceRonda * altoSeccion
      columna.rondas.push({ ronda, tituloY: inicio + tituloAlto / 2 })
      const inicioLlaves = inicio + tituloAlto
      const altoLlaves = altoSeccion - tituloAlto - (definicion.lado === 'CENTRO' && indiceRonda === definicion.rondas.length - 1 ? 0 : 0)
      const grupos: LlaveImagen[][] = []
      if (definicion.lado === 'CENTRO') {
        ronda.llaves.forEach((llave) => grupos.push([llave]))
      } else {
        for (let i = 0; i < ronda.llaves.length; i += 2) grupos.push(ronda.llaves.slice(i, i + 2))
      }
      const altoGrupo = altoLlaves / Math.max(1, grupos.length)
      grupos.forEach((grupo, indiceGrupo) => {
        const grupoInicio = inicioLlaves + indiceGrupo * altoGrupo
        const pareja: CasilleroCuadro[] = []
        const hueco = separacionEntreCruces * escala
        const altoBloque = grupo.reduce((suma, llave) => suma + altoDeLlave(llave), 0) + hueco * Math.max(0, grupo.length - 1)
        let cursorY = grupoInicio + (altoGrupo - altoBloque) / 2
        grupo.forEach((llave) => {
          const alto = altoDeLlave(llave)
          const centroY = cursorY + alto / 2
          cursorY += alto + hueco
          const casillero = { llave, x, y: centroY - alto / 2, alto, centro: centroY, ronda: indiceRonda }
          pareja.push(casillero)
          columna.casilleros.push(casillero)
        })
        columna.parejas.push({ casilleros: pareja })
      })
    })
    return columna
  })

  const posicionesEtiqueta = (columna: ColumnaCuadro) => columna.rondas.map(({ tituloY }, indiceRonda) => {
    const deRonda = columna.casilleros.filter((casillero) => casillero.ronda === indiceRonda)
    const tope = deRonda.length > 0 ? Math.min(...deRonda.map((casillero) => casillero.y)) : tituloY + 40
    return Math.max(tituloY, tope - 14 - 15)
  })
  const limites = columnas.flatMap((columna) => [
    ...columna.casilleros.flatMap((casillero) => [casillero.y, casillero.y + casillero.alto]),
    ...posicionesEtiqueta(columna).flatMap((etiquetaY) => [etiquetaY - 15, etiquetaY + 15]),
  ])
  if (limites.length > 0) {
    const limiteSuperior = arriba
    const limiteInferior = MARCO_ALTO - 24
    const topeDiagrama = Math.min(...limites)
    const baseDiagrama = Math.max(...limites)
    const altoDiagrama = baseDiagrama - topeDiagrama
    const centroImagen = MARCO_ALTO / 2
    const topeCentrado = centroImagen - altoDiagrama / 2
    const topeDeseado = Math.max(limiteSuperior, Math.min(topeCentrado, limiteInferior - altoDiagrama))
    const desplazamiento = topeDeseado - topeDiagrama
    columnas.forEach((columna) => {
      columna.casilleros.forEach((casillero) => {
        casillero.y += desplazamiento
        casillero.centro += desplazamiento
      })
      columna.rondas.forEach((ronda) => {
        ronda.tituloY += desplazamiento
      })
    })
  }

  ctx.strokeStyle = '#35C8FF'
  ctx.lineWidth = Math.max(2, px(2.6))
  ctx.lineJoin = 'round'
  ctx.lineCap = 'round'
  ctx.shadowColor = 'rgba(40, 190, 255, 0.9)'
  ctx.shadowBlur = px(8)
  columnas.forEach((columna, indice) => {
    if (columna.lado === 'CENTRO') return
    const haciaDerecha = columna.lado === 'IZQUIERDA'
    const indiceDestino = haciaDerecha ? indice + 1 : indice - 1
    const destino = columnas[indiceDestino]
    const bordeSalida = haciaDerecha ? columna.x + anchoColumna : columna.x
    const bordeDestino = destino
      ? (haciaDerecha ? destino.x : destino.x + anchoColumna)
      : bordeSalida + (haciaDerecha ? separacion : -separacion)
    const union = (bordeSalida + bordeDestino) / 2
    const destinos = destino?.casilleros ?? []
    const haciaFinal = destino?.lado === 'CENTRO'
    const direccion = haciaDerecha ? 1 : -1

    columna.parejas.forEach((pareja, indicePareja) => {
      if (pareja.casilleros.length === 0) return
      const objetivo = destinos[Math.min(indicePareja, Math.max(0, destinos.length - 1))]
      const origenes = pareja.casilleros.map((casillero) => casillero.centro)
      const medio = origenes.reduce((suma, valor) => suma + valor, 0) / origenes.length
      const llegada = objetivo ? objetivo.centro : medio
      const finLinea = haciaFinal ? bordeDestino - direccion * 12 : bordeDestino
      ctx.beginPath()
      origenes.forEach((y) => {
        ctx.moveTo(px(bordeSalida), py(y))
        ctx.lineTo(px(pareja.casilleros.length > 1 ? union : finLinea), py(y))
      })
      if (pareja.casilleros.length > 1) {
        ctx.moveTo(px(union), py(Math.min(...origenes)))
        ctx.lineTo(px(union), py(Math.max(...origenes)))
        ctx.moveTo(px(union), py(medio))
        ctx.lineTo(px(finLinea), py(medio))
        if (Math.abs(llegada - medio) >= 1) {
          ctx.lineTo(px(finLinea), py(llegada))
        }
      } else if (objetivo && Math.abs(llegada - medio) >= 1) {
        ctx.lineTo(px(finLinea), py(medio))
        ctx.lineTo(px(finLinea), py(llegada))
      }
      ctx.stroke()

      if (haciaFinal) {
        const puntaX = bordeDestino - direccion * 2
        const baseX = puntaX - direccion * 11
        const yFlecha = llegada
        ctx.beginPath()
        ctx.moveTo(px(baseX), py(yFlecha))
        ctx.lineTo(px(puntaX), py(yFlecha))
        ctx.moveTo(px(puntaX - direccion * 7), py(yFlecha - 7))
        ctx.lineTo(px(puntaX), py(yFlecha))
        ctx.lineTo(px(puntaX - direccion * 7), py(yFlecha + 7))
        ctx.stroke()
      }
    })
  })
  ctx.shadowColor = 'transparent'
  ctx.shadowBlur = 0

  columnas.forEach((columna) => {
    const etiquetas = posicionesEtiqueta(columna)
    columna.rondas.forEach(({ ronda }, indiceRonda) => {
      dibujarEtiquetaFase(ctx, ronda.nombre, columna.x + anchoColumna / 2, etiquetas[indiceRonda], anchoColumna, px, py)
    })
    columna.casilleros.forEach((casillero) => dibujarCasilleros(ctx, casillero, anchoColumna, altoRanura, px, py))
  })

  ctx.restore()
}

function fondoAzul(ctx: CanvasRenderingContext2D, y: number, alto: number, claro: boolean) {
  const degradado = ctx.createLinearGradient(0, y, 0, y + alto)
  if (claro) {
    degradado.addColorStop(0, '#1769C8')
    degradado.addColorStop(0.5, '#0B3F8C')
    degradado.addColorStop(1, '#08306E')
  } else {
    degradado.addColorStop(0, '#0A3A86')
    degradado.addColorStop(0.45, '#06265F')
    degradado.addColorStop(1, '#03183F')
  }
  return degradado
}

function trazoLuminoso(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  radio: number,
  grosor: number,
  px: (valor: number) => number,
) {
  ctx.save()
  ctx.beginPath()
  ctx.roundRect(x, y, w, h, radio)
  ctx.strokeStyle = '#55D6FF'
  ctx.lineWidth = grosor
  ctx.shadowColor = 'rgba(45, 195, 255, 0.95)'
  ctx.shadowBlur = px(10)
  ctx.stroke()
  ctx.shadowBlur = 0
  ctx.strokeStyle = '#BDEFFF'
  ctx.lineWidth = Math.max(1, grosor * 0.35)
  ctx.stroke()
  ctx.restore()
}

function dibujarEtiquetaFase(
  ctx: CanvasRenderingContext2D,
  nombre: string,
  centroX: number,
  centroY: number,
  anchoColumna: number,
  px: (valor: number) => number,
  py: (valor: number) => number,
) {
  const texto = nombre.toUpperCase()
  let tamano = px(16)
  ctx.font = fuente(tamano, 'Arial', true, false)
  const maximo = px(anchoColumna - 18)
  while (tamano > px(9) && ctx.measureText(texto).width > maximo) {
    tamano -= 1
    ctx.font = fuente(tamano, 'Arial', true, false)
  }
  const ancho = Math.min(px(anchoColumna), ctx.measureText(texto).width + px(28))
  const alto = py(30)
  const x = px(centroX) - ancho / 2
  const y = py(centroY) - alto / 2
  const fondo = ctx.createLinearGradient(0, y, 0, y + alto)
  fondo.addColorStop(0, '#FFE27A')
  fondo.addColorStop(0.5, '#F5B82E')
  fondo.addColorStop(1, '#D98A0B')
  ctx.beginPath()
  ctx.roundRect(x, y, ancho, alto, alto / 2)
  ctx.fillStyle = fondo
  ctx.save()
  ctx.shadowColor = 'rgba(255, 190, 40, 0.85)'
  ctx.shadowBlur = px(12)
  ctx.fill()
  ctx.restore()
  ctx.beginPath()
  ctx.roundRect(x, y, ancho, alto, alto / 2)
  ctx.strokeStyle = '#FFF3C4'
  ctx.lineWidth = Math.max(1.5, px(2))
  ctx.stroke()
  ctx.font = fuente(tamano, 'Arial', true, false)
  ctx.fillStyle = '#10264A'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(texto, px(centroX), py(centroY) + py(1))
}

function dibujarCasilleros(
  ctx: CanvasRenderingContext2D,
  casillero: CasilleroCuadro,
  ancho: number,
  altoRanura: number,
  px: (valor: number) => number,
  py: (valor: number) => number,
) {
  const ranuras = ranurasVisibles(casillero.llave)
  const x = px(casillero.x)
  const y = py(casillero.y)
  const w = px(ancho)
  const conSeparacion = ranuras.length > 1
  const radio = 0
  const separacionRanuras = conSeparacion ? py(12 * (altoRanura / 42)) : 0

  ranuras.forEach((ranura, indice) => {
    const filaX = x
    const filaW = w
    const filaAlto = py(altoRanura)
    const filaY = y + indice * (filaAlto + separacionRanuras)
    const avanza = Boolean(ranura.nombre) && ranura.equipo && ranura.gana

    ctx.beginPath()
    ctx.roundRect(filaX, filaY, filaW, filaAlto, radio)
    ctx.fillStyle = fondoAzul(ctx, filaY, filaAlto, avanza)
    ctx.fill()
    trazoLuminoso(ctx, filaX, filaY, filaW, filaAlto, radio, Math.max(1.5, px(2)), px)

    if (!ranura.nombre && ranura.goles == null) return

    const margenTexto = px(8)
    let anchoGoles = 0
    const centroY = filaY + filaAlto / 2
    if (ranura.goles != null) {
      const goles = String(ranura.goles)
      ctx.font = fuente(Math.min(px(16), filaAlto * 0.48), 'Arial', true, false)
      const caja = Math.max(px(22), ctx.measureText(goles).width + px(10))
      const cajaAlto = Math.min(filaAlto - py(8), py(24))
      const cajaX = filaX + filaW - margenTexto - caja
      ctx.beginPath()
      ctx.rect(cajaX, centroY - cajaAlto / 2, caja, cajaAlto)
      ctx.fillStyle = 'rgba(30, 130, 230, 0.55)'
      ctx.fill()
      ctx.strokeStyle = '#8FE3FF'
      ctx.lineWidth = Math.max(1, px(1))
      ctx.stroke()
      ctx.fillStyle = '#FFFFFF'
      ctx.textAlign = 'center'
      ctx.textBaseline = 'middle'
      ctx.fillText(goles, cajaX + caja / 2, centroY + py(1))
      anchoGoles = caja + px(6)
    }

    if (!ranura.nombre) return
    const texto = ranura.nombre.toUpperCase()
    const anchoTexto = Math.max(px(12), filaW - margenTexto * 2 - anchoGoles)
    let tamano = Math.min(px(18), filaAlto * 0.46)
    ctx.font = fuente(tamano, 'Arial', true, false)
    while (tamano > px(5) && ctx.measureText(texto).width > anchoTexto) {
      tamano -= 0.25
      ctx.font = fuente(tamano, 'Arial', true, false)
    }
    ctx.fillStyle = '#FFFFFF'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    const centroTexto = filaX + margenTexto + anchoTexto / 2
    const visible = ctx.measureText(texto).width > anchoTexto ? recortar(ctx, texto, anchoTexto) : texto
    ctx.fillText(visible, centroTexto, centroY + py(1))
  })
}
