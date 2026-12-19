package com.away.core.competition;

import com.away.core.auth.AppUser;
import com.away.core.auth.AppUserRepository;
import com.away.core.auth.League;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ReporteCobrosService {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter GENERADO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private static final int AMARILLO_R = 0xF5;
    private static final int AMARILLO_G = 0xC5;
    private static final int AMARILLO_B = 0x18;
    private static final int ROJO_R = 0xC6;
    private static final int ROJO_G = 0x28;
    private static final int ROJO_B = 0x28;
    private static final int FILAS_EN_HOJA = 24;

    private final EditionRepository editions;
    private final CategoryRepository categories;
    private final JornadaRepository jornadas;
    private final PartidoRepository partidos;
    private final TeamRepository teams;
    private final TarjetaRepository catalogo;
    private final TarjetaJugadorRepository tarjetasJugadores;
    private final PartidoCobroRepository cobros;
    private final PartidoCobroDetalleRepository detalles;
    private final PartidoArbitroRepository asignaciones;
    private final ArbitroRepository arbitros;
    private final PlayerRepository jugadores;
    private final PartidoSancionRepository partidosSanciones;
    private final PartidoSancionDetalleRepository sancionesDetalle;
    private final SancionJugadorRepository sancionesJugador;
    private final AppUserRepository users;

    public ReporteCobrosService(EditionRepository editions, CategoryRepository categories, JornadaRepository jornadas,
                                PartidoRepository partidos, TeamRepository teams, TarjetaRepository catalogo,
                                TarjetaJugadorRepository tarjetasJugadores, PartidoCobroRepository cobros,
                                PartidoCobroDetalleRepository detalles, PartidoArbitroRepository asignaciones,
                                ArbitroRepository arbitros, PlayerRepository jugadores,
                                PartidoSancionRepository partidosSanciones,
                                PartidoSancionDetalleRepository sancionesDetalle,
                                SancionJugadorRepository sancionesJugador, AppUserRepository users) {
        this.editions = editions;
        this.categories = categories;
        this.jornadas = jornadas;
        this.partidos = partidos;
        this.teams = teams;
        this.catalogo = catalogo;
        this.tarjetasJugadores = tarjetasJugadores;
        this.cobros = cobros;
        this.detalles = detalles;
        this.asignaciones = asignaciones;
        this.arbitros = arbitros;
        this.jugadores = jugadores;
        this.partidosSanciones = partidosSanciones;
        this.sancionesDetalle = sancionesDetalle;
        this.sancionesJugador = sancionesJugador;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public byte[] cobros(UUID editionId, UUID categoryId, LocalDate fecha) {
        Preparado preparado = preparar(editionId, categoryId, fecha);
        String cuerpo = preparado.filas.isEmpty()
                ? "<p class=\"vacio\">No hay partidos en esta fecha.</p>"
                : tablas(preparado.filas);
        return ReportePdf.deHtml(documento(preparado.liga, preparado.subtitulo, cuerpo));
    }

    @Transactional(readOnly = true)
    public CobrosVista vista(UUID editionId, UUID categoryId, LocalDate fecha) {
        Preparado preparado = preparar(editionId, categoryId, fecha);
        List<FilaCobroVista> filas = new ArrayList<>();
        BigDecimal arbitraje = cero();
        BigDecimal tarjetas = cero();
        BigDecimal suspensiones = cero();
        BigDecimal efectivo = cero();
        BigDecimal transferencia = cero();
        int numero = 1;
        for (Fila fila : preparado.filas) {
            BigDecimal tarjetasFila = fila.amarillas.add(fila.rojas);
            BigDecimal total = fila.arbitraje.add(tarjetasFila).add(fila.suspensiones);
            BigDecimal cobrado = fila.efectivo.add(fila.transferencia);
            filas.add(new FilaCobroVista(
                    numero++,
                    fila.hora == null ? "Sin hora" : fila.hora,
                    fila.categoria,
                    fila.jornada,
                    fila.partido,
                    monto(fila.arbitraje),
                    monto(tarjetasFila),
                    monto(fila.suspensiones),
                    monto(total),
                    monto(fila.efectivo),
                    monto(fila.transferencia),
                    monto(cobrado)));
            arbitraje = arbitraje.add(fila.arbitraje);
            tarjetas = tarjetas.add(tarjetasFila);
            suspensiones = suspensiones.add(fila.suspensiones);
            efectivo = efectivo.add(fila.efectivo);
            transferencia = transferencia.add(fila.transferencia);
        }
        return new CobrosVista(
                filas,
                monto(arbitraje),
                monto(tarjetas),
                monto(suspensiones),
                monto(arbitraje.add(tarjetas).add(suspensiones)),
                monto(efectivo),
                monto(transferencia),
                monto(efectivo.add(transferencia)));
    }

    private Preparado preparar(UUID editionId, UUID categoryId, LocalDate fecha) {
        if (fecha == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige una fecha");
        }
        Edition edition = editions.findById(editionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La edición no existe"));
        League liga = edition.getLeague();
        assertRead(liga.getId());
        List<Category> elegidas = categorias(edition, categoryId);
        String subtitulo = fecha.format(DIA);
        if (categoryId != null && elegidas.size() == 1) {
            subtitulo = subtitulo + " · " + elegidas.get(0).getName();
        }
        return new Preparado(liga, subtitulo, filas(liga.getId(), elegidas, fecha));
    }

    private List<Category> categorias(Edition edition, UUID categoryId) {
        List<Category> elegidas = new ArrayList<>();
        boolean encontrada = categoryId == null;
        for (Category categoria : categories.findByEdition_IdAndEstadoOrderByNameAsc(edition.getId(), "ACTIVO")) {
            if (categoryId == null || categoryId.equals(categoria.getId())) {
                elegidas.add(categoria);
                encontrada = true;
            }
        }
        if (!encontrada) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría no pertenece a esta edición");
        }
        return elegidas;
    }

    private List<Fila> filas(UUID ligaId, List<Category> elegidas, LocalDate fecha) {
        List<UUID> categorias = new ArrayList<>();
        Map<UUID, String> nombreCategoria = new HashMap<>();
        for (Category categoria : elegidas) {
            categorias.add(categoria.getId());
            nombreCategoria.put(categoria.getId(), categoria.getName());
        }
        if (categorias.isEmpty()) {
            return new ArrayList<>();
        }
        Map<UUID, Jornada> porJornada = new HashMap<>();
        for (Jornada jornada : jornadas.findByIdCategoriaInAndEstado(categorias, "ACTIVO")) {
            porJornada.put(jornada.getId(), jornada);
        }
        List<Partido> delDia = new ArrayList<>();
        for (Partido partido : partidos.findByIdCategoriaInAndEstado(categorias, "ACTIVO")) {
            Jornada jornada = porJornada.get(partido.getIdJornada());
            if (jornada == null) {
                continue;
            }
            LocalDate dia = partido.getFecha() != null ? partido.getFecha() : jornada.getFecha();
            if (fecha.equals(dia)) {
                delDia.add(partido);
            }
        }
        Map<UUID, Team> equipos = equipos(delDia);
        Map<UUID, String> nombreEquipo = nombresEquipo(equipos);
        Map<UUID, Jornada> eliminacionPorEquipo = eliminacionPorEquipo(equipos, porJornada);
        Set<UUID> eliminadosSinJornada = eliminadosSinJornada(equipos);
        delDia.sort(Comparator
                .comparing((Partido partido) -> textoHora(partido.getHora()), Comparator.nullsLast(String::compareTo))
                .thenComparing(partido -> nombreCategoria.getOrDefault(partido.getIdCategoria(), ""))
                .thenComparing(partido -> nombreJornada(porJornada.get(partido.getIdJornada())))
                .thenComparingInt(Partido::getOrden));
        Map<String, Montos> montos = montos(ligaId, delDia, eliminacionPorEquipo, eliminadosSinJornada, categorias, porJornada);
        Map<UUID, BigDecimal> cobroCategoria = new HashMap<>();
        for (Category categoria : elegidas) {
            cobroCategoria.put(categoria.getId(), monto(categoria.getValorCobroEquipo()));
        }
        Map<UUID, Integer> arbitrosPorPartido = arbitrosActivos(delDia);
        for (Partido partido : delDia) {
            int factor = Math.max(1, arbitrosPorPartido.getOrDefault(partido.getId(), 0));
            BigDecimal porEquipo = cobroCategoria.getOrDefault(partido.getIdCategoria(), cero())
                    .multiply(BigDecimal.valueOf(factor));
            sumarArbitraje(montos, partido, partido.getIdEquipoLocal(), porEquipo, eliminacionPorEquipo, eliminadosSinJornada, porJornada);
            sumarArbitraje(montos, partido, partido.getIdEquipoVisita(), porEquipo, eliminacionPorEquipo, eliminadosSinJornada, porJornada);
        }
        List<Fila> filas = new ArrayList<>();
        for (Partido partido : delDia) {
            String hora = textoHora(partido.getHora());
            String categoria = nombreCategoria.getOrDefault(partido.getIdCategoria(), "");
            String jornada = nombreJornada(porJornada.get(partido.getIdJornada()));
            String local = nombreEquipo.getOrDefault(partido.getIdEquipoLocal(), "Por definir");
            String visita = nombreEquipo.getOrDefault(partido.getIdEquipoVisita(), "Por definir");
            String cruce = local + " VS " + visita;
            filas.add(fila(hora, categoria, jornada, cruce, sumar(
                    montos.get(llave(partido.getId(), partido.getIdEquipoLocal())),
                    montos.get(llave(partido.getId(), partido.getIdEquipoVisita())))));
        }
        return filas;
    }

    private Map<String, Montos> montos(UUID ligaId, List<Partido> delDia, Map<UUID, Jornada> eliminacionPorEquipo,
                                      Set<UUID> eliminadosSinJornada, List<UUID> categorias, Map<UUID, Jornada> porJornada) {
        Map<String, Montos> porEquipo = new HashMap<>();
        if (delDia.isEmpty()) {
            return porEquipo;
        }
        List<UUID> ids = new ArrayList<>();
        for (Partido partido : delDia) {
            ids.add(partido.getId());
        }
        Map<UUID, Partido> porPartido = new HashMap<>();
        for (Partido partido : partidos.findByIdCategoriaInAndEstado(categorias, "ACTIVO")) {
            porPartido.put(partido.getId(), partido);
        }
        Map<String, UUID> equipoDeJugador = equipoDeJugador(categorias);
        Map<String, UUID> cobroDeEste = new HashMap<>();
        for (PartidoCobro cobro : cobros.activosDePartidos(ids)) {
            cobroDeEste.put(llave(cobro.getIdPartido(), cobro.getIdEquipo()), cobro.getId());
        }
        Map<UUID, Set<UUID>> cobrosDeTarjeta = new HashMap<>();
        Map<UUID, Set<UUID>> cobrosDeSancion = new HashMap<>();
        for (PartidoCobroDetalle detalle : detalles.cargosActivos()) {
            if ("TARJETA".equals(detalle.getTipo()) && detalle.getIdTarjetaJugador() != null) {
                cobrosDeTarjeta.computeIfAbsent(detalle.getIdTarjetaJugador(), clave -> new HashSet<>())
                        .add(detalle.getIdPartidoCobro());
            } else if ("SANCION".equals(detalle.getTipo()) && detalle.getIdPartidoSancionDetalle() != null) {
                cobrosDeSancion.computeIfAbsent(detalle.getIdPartidoSancionDetalle(), clave -> new HashSet<>())
                        .add(detalle.getIdPartidoCobro());
            }
        }
        Map<UUID, List<TarjetaJugador>> tarjetasCategoria = new HashMap<>();
        Map<UUID, List<PartidoSancion>> sancionesCategoria = new HashMap<>();
        List<UUID> idsSancion = new ArrayList<>();
        for (UUID categoria : categorias) {
            tarjetasCategoria.put(categoria, tarjetasJugadores.activasDeCategoria(categoria));
            List<PartidoSancion> sanciones = partidosSanciones.activasDeCategoria(categoria);
            sancionesCategoria.put(categoria, sanciones);
            for (PartidoSancion sancion : sanciones) {
                idsSancion.add(sancion.getId());
            }
        }
        Map<UUID, List<PartidoSancionDetalle>> detallePorSancion = new HashMap<>();
        Set<UUID> idsCatalogo = new HashSet<>();
        if (!idsSancion.isEmpty()) {
            for (PartidoSancionDetalle detalle : sancionesDetalle.findByIdPartidoSancionIn(idsSancion)) {
                detallePorSancion.computeIfAbsent(detalle.getIdPartidoSancion(), clave -> new ArrayList<>()).add(detalle);
                idsCatalogo.add(detalle.getIdSancionJugador());
            }
        }
        Map<UUID, SancionJugador> catalogoSancion = new HashMap<>();
        if (!idsCatalogo.isEmpty()) {
            for (SancionJugador sancion : sancionesJugador.findAllById(idsCatalogo)) {
                catalogoSancion.put(sancion.getId(), sancion);
            }
        }
        BigDecimal costoAmarillo = costoDe(cercano(ligaId, true, null));
        BigDecimal costoRojo = costoDe(cercano(ligaId, false, idDe(cercano(ligaId, true, null))));
        for (Partido partido : delDia) {
            sumarCargosPendientes(porEquipo, partido, partido.getIdEquipoLocal(), eliminacionPorEquipo, eliminadosSinJornada,
                    porJornada, porPartido, equipoDeJugador, cobroDeEste, cobrosDeTarjeta, cobrosDeSancion, tarjetasCategoria,
                    sancionesCategoria, detallePorSancion, catalogoSancion, costoAmarillo, costoRojo);
            sumarCargosPendientes(porEquipo, partido, partido.getIdEquipoVisita(), eliminacionPorEquipo, eliminadosSinJornada,
                    porJornada, porPartido, equipoDeJugador, cobroDeEste, cobrosDeTarjeta, cobrosDeSancion, tarjetasCategoria,
                    sancionesCategoria, detallePorSancion, catalogoSancion, costoAmarillo, costoRojo);
        }
        for (PartidoCobro cobro : cobros.activosDePartidos(ids)) {
            Partido partido = porPartido.get(cobro.getIdPartido());
            if (partido == null || omitirEquipo(cobro.getIdEquipo(), partido, eliminacionPorEquipo, eliminadosSinJornada, porJornada)) {
                continue;
            }
            Montos montos = porEquipo.computeIfAbsent(llave(cobro.getIdPartido(), cobro.getIdEquipo()), clave -> new Montos());
            montos.efectivo = montos.efectivo.add(monto(cobro.getValorCobroEfectivo()));
            montos.transferencia = montos.transferencia.add(monto(cobro.getValorCobroTransferencia()));
        }
        return porEquipo;
    }

    private Map<UUID, Integer> arbitrosActivos(List<Partido> delDia) {
        Map<UUID, Integer> conteo = new HashMap<>();
        if (delDia.isEmpty()) {
            return conteo;
        }
        List<UUID> ids = new ArrayList<>();
        for (Partido partido : delDia) {
            ids.add(partido.getId());
        }
        List<PartidoArbitro> asignados = asignaciones.activosDePartidos(ids);
        Set<UUID> arbitroIds = new HashSet<>();
        for (PartidoArbitro asignado : asignados) {
            arbitroIds.add(asignado.getIdArbitro());
        }
        Set<UUID> activos = new HashSet<>();
        if (!arbitroIds.isEmpty()) {
            for (Arbitro arbitro : arbitros.findAllById(arbitroIds)) {
                if ("ACTIVO".equals(arbitro.getEstado())) {
                    activos.add(arbitro.getId());
                }
            }
        }
        for (PartidoArbitro asignado : asignados) {
            if (activos.contains(asignado.getIdArbitro())) {
                conteo.merge(asignado.getIdPartido(), 1, Integer::sum);
            }
        }
        return conteo;
    }

    private void sumarArbitraje(Map<String, Montos> montos, Partido partido, UUID equipo, BigDecimal valor,
                               Map<UUID, Jornada> eliminacionPorEquipo, Set<UUID> eliminadosSinJornada,
                               Map<UUID, Jornada> porJornada) {
        if (omitirEquipo(equipo, partido, eliminacionPorEquipo, eliminadosSinJornada, porJornada)) {
            return;
        }
        Montos destino = montos.computeIfAbsent(llave(partido.getId(), equipo), clave -> new Montos());
        destino.arbitraje = destino.arbitraje.add(valor);
    }

    private boolean omitirEquipo(UUID equipo, Partido partido, Map<UUID, Jornada> eliminacionPorEquipo,
                                 Set<UUID> eliminadosSinJornada, Map<UUID, Jornada> porJornada) {
        if (equipo == null) {
            return true;
        }
        if (eliminadosSinJornada.contains(equipo)) {
            return true;
        }
        Jornada desde = eliminacionPorEquipo.get(equipo);
        if (desde == null || partido == null) {
            return false;
        }
        Jornada actual = porJornada.get(partido.getIdJornada());
        if (actual == null) {
            return false;
        }
        if (!desde.getIdCategoria().equals(actual.getIdCategoria())) {
            return false;
        }
        return actual.getNumero() >= desde.getNumero();
    }

    private Map<String, UUID> equipoDeJugador(List<UUID> categorias) {
        Map<String, UUID> equipoDeJugador = new HashMap<>();
        if (categorias.isEmpty()) {
            return equipoDeJugador;
        }
        for (Player jugador : jugadores.deCategorias(categorias)) {
            TeamEntry entrada = jugador.getTeamEntry();
            if (entrada == null || entrada.getCategory() == null || entrada.getTeam() == null) {
                continue;
            }
            equipoDeJugador.put(llave(entrada.getCategory().getId(), jugador.getId()), entrada.getTeam().getId());
        }
        return equipoDeJugador;
    }

    private void sumarCargosPendientes(Map<String, Montos> porEquipo, Partido partido, UUID equipo,
                                      Map<UUID, Jornada> eliminacionPorEquipo, Set<UUID> eliminadosSinJornada,
                                      Map<UUID, Jornada> porJornada,
                                      Map<UUID, Partido> porPartido, Map<String, UUID> equipoDeJugador,
                                      Map<String, UUID> cobroDeEste, Map<UUID, Set<UUID>> cobrosDeTarjeta,
                                      Map<UUID, Set<UUID>> cobrosDeSancion,
                                      Map<UUID, List<TarjetaJugador>> tarjetasCategoria,
                                      Map<UUID, List<PartidoSancion>> sancionesCategoria,
                                      Map<UUID, List<PartidoSancionDetalle>> detallePorSancion,
                                      Map<UUID, SancionJugador> catalogoSancion, BigDecimal costoAmarillo,
                                      BigDecimal costoRojo) {
        if (omitirEquipo(equipo, partido, eliminacionPorEquipo, eliminadosSinJornada, porJornada)) {
            return;
        }
        UUID cobroEste = cobroDeEste.get(llave(partido.getId(), equipo));
        Montos montos = porEquipo.computeIfAbsent(llave(partido.getId(), equipo), clave -> new Montos());
        UUID categoria = partido.getIdCategoria();
        for (TarjetaJugador tarjeta : tarjetasCategoria.getOrDefault(categoria, List.of())) {
            if (cobradoEnOtro(tarjeta.getId(), cobroEste, cobrosDeTarjeta)
                    || partido.getId().equals(tarjeta.getIdPartido())) {
                continue;
            }
            if (!equipo.equals(equipoDeJugador.get(llave(categoria, tarjeta.getIdJugador())))) {
                continue;
            }
            Partido origen = porPartido.get(tarjeta.getIdPartido());
            if (!primerCobroDelEquipo(origen, partido, equipo, porPartido, porJornada)) {
                continue;
            }
            if (tarjeta.getAmarillas() == null && tarjeta.getRojas() == null) {
                continue;
            }
            if (tarjeta.getAmarillas() != null) {
                montos.amarillas = montos.amarillas.add(costoAmarillo.multiply(BigDecimal.valueOf(tarjeta.getAmarillas())));
            }
            if (tarjeta.getRojas() != null) {
                montos.rojas = montos.rojas.add(costoRojo.multiply(BigDecimal.valueOf(tarjeta.getRojas())));
            }
        }
        for (PartidoSancion sancion : sancionesCategoria.getOrDefault(categoria, List.of())) {
            if (partido.getId().equals(sancion.getIdPartido())) {
                continue;
            }
            if (!equipo.equals(equipoDeJugador.get(llave(categoria, sancion.getIdJugador())))) {
                continue;
            }
            Partido origen = porPartido.get(sancion.getIdPartido());
            if (!primerCobroDelEquipo(origen, partido, equipo, porPartido, porJornada)) {
                continue;
            }
            for (PartidoSancionDetalle detalle : detallePorSancion.getOrDefault(sancion.getId(), List.of())) {
                if (!"ACTIVO".equals(detalle.getEstado())
                        || cobradoEnOtro(detalle.getId(), cobroEste, cobrosDeSancion)) {
                    continue;
                }
                SancionJugador catalogo = catalogoSancion.get(detalle.getIdSancionJugador());
                montos.suspensiones = montos.suspensiones.add(catalogo == null || catalogo.getCosto() == null
                        ? cero() : catalogo.getCosto().setScale(2, RoundingMode.HALF_UP));
            }
        }
    }

    private boolean cobradoEnOtro(UUID cargo, UUID cobroEste, Map<UUID, Set<UUID>> cobrosPorCargo) {
        Set<UUID> cobros = cobrosPorCargo.get(cargo);
        if (cobros == null || cobros.isEmpty()) {
            return false;
        }
        if (cobroEste == null) {
            return true;
        }
        for (UUID cobro : cobros) {
            if (!cobroEste.equals(cobro)) {
                return true;
            }
        }
        return false;
    }

    private boolean primerCobroDelEquipo(Partido origen, Partido actual, UUID equipo,
                                        Map<UUID, Partido> porPartido, Map<UUID, Jornada> porJornada) {
        if (origen == null || actual == null || equipo == null || origen.getId().equals(actual.getId())) {
            return false;
        }
        if (!esPrevia(origen, actual, porJornada)) {
            return false;
        }
        LocalDate diaActual = fechaDe(actual, porJornada);
        for (Partido otro : porPartido.values()) {
            if (otro.getId().equals(origen.getId()) || otro.getId().equals(actual.getId())) {
                continue;
            }
            if (!juega(otro, equipo)) {
                continue;
            }
            LocalDate diaOtro = fechaDe(otro, porJornada);
            if (diaActual == null || diaOtro == null || !diaActual.equals(diaOtro)) {
                continue;
            }
            if (esPrevia(origen, otro, porJornada) && esPrevia(otro, actual, porJornada)) {
                return false;
            }
        }
        return true;
    }

    private boolean juega(Partido partido, UUID equipo) {
        return equipo.equals(partido.getIdEquipoLocal()) || equipo.equals(partido.getIdEquipoVisita());
    }

    private boolean esPrevia(Partido origen, Partido actual, Map<UUID, Jornada> porJornada) {
        LocalDateTime momentoOrigen = momentoDe(origen, porJornada);
        LocalDateTime momentoActual = momentoDe(actual, porJornada);
        if (momentoOrigen != null && momentoActual != null) {
            return momentoOrigen.isBefore(momentoActual);
        }
        Jornada jornadaOrigen = porJornada.get(origen.getIdJornada());
        Jornada jornadaActual = porJornada.get(actual.getIdJornada());
        if (jornadaOrigen != null && jornadaActual != null) {
            return jornadaOrigen.getNumero() < jornadaActual.getNumero();
        }
        return false;
    }

    private LocalDateTime momentoDe(Partido partido, Map<UUID, Jornada> porJornada) {
        LocalDate fecha = fechaDe(partido, porJornada);
        if (fecha == null) {
            return null;
        }
        LocalTime hora = partido.getHora();
        return hora == null ? fecha.atStartOfDay() : fecha.atTime(hora);
    }

    private LocalDate fechaDe(Partido partido, Map<UUID, Jornada> porJornada) {
        if (partido.getFecha() != null) {
            return partido.getFecha();
        }
        Jornada jornada = porJornada.get(partido.getIdJornada());
        return jornada == null ? null : jornada.getFecha();
    }

    private Map<UUID, Team> equipos(List<Partido> delDia) {
        Set<UUID> ids = new HashSet<>();
        for (Partido partido : delDia) {
            if (partido.getIdEquipoLocal() != null) {
                ids.add(partido.getIdEquipoLocal());
            }
            if (partido.getIdEquipoVisita() != null) {
                ids.add(partido.getIdEquipoVisita());
            }
        }
        Map<UUID, Team> equipos = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Team equipo : teams.findAllById(ids)) {
                equipos.put(equipo.getId(), equipo);
            }
        }
        return equipos;
    }

    private Map<UUID, String> nombresEquipo(Map<UUID, Team> equipos) {
        Map<UUID, String> nombres = new HashMap<>();
        for (Team equipo : equipos.values()) {
            nombres.put(equipo.getId(), equipo.getName());
        }
        return nombres;
    }

    private Map<UUID, Jornada> eliminacionPorEquipo(Map<UUID, Team> equipos, Map<UUID, Jornada> porJornada) {
        Map<UUID, Jornada> eliminacion = new HashMap<>();
        Set<UUID> faltantes = new HashSet<>();
        for (Team equipo : equipos.values()) {
            if (equipo.getIdJornadaEliminacion() == null) {
                continue;
            }
            Jornada jornada = porJornada.get(equipo.getIdJornadaEliminacion());
            if (jornada != null) {
                eliminacion.put(equipo.getId(), jornada);
            } else {
                faltantes.add(equipo.getIdJornadaEliminacion());
            }
        }
        if (!faltantes.isEmpty()) {
            for (Jornada jornada : jornadas.findAllById(faltantes)) {
                porJornada.putIfAbsent(jornada.getId(), jornada);
            }
            for (Team equipo : equipos.values()) {
                if (equipo.getIdJornadaEliminacion() == null || eliminacion.containsKey(equipo.getId())) {
                    continue;
                }
                Jornada jornada = porJornada.get(equipo.getIdJornadaEliminacion());
                if (jornada != null) {
                    eliminacion.put(equipo.getId(), jornada);
                }
            }
        }
        return eliminacion;
    }

    private Set<UUID> eliminadosSinJornada(Map<UUID, Team> equipos) {
        Set<UUID> eliminados = new HashSet<>();
        for (Team equipo : equipos.values()) {
            if (equipo.isEliminado() && equipo.getIdJornadaEliminacion() == null) {
                eliminados.add(equipo.getId());
            }
        }
        return eliminados;
    }

    private String nombreJornada(Jornada jornada) {
        if (jornada == null || jornada.getNombre() == null) {
            return "";
        }
        return jornada.getNombre();
    }

    private String tablas(List<Fila> filas) {
        String suspensiones = haySuspensiones(filas) ? tablaSuspensiones(filas) : "";
        return tablaResumen(filas) + tablaArbitraje(filas) + tablaTarjetas(filas) + suspensiones;
    }

    private boolean haySuspensiones(List<Fila> filas) {
        for (Fila fila : filas) {
            if (fila.suspensiones.signum() > 0) {
                return true;
            }
        }
        return false;
    }

    private String tablaArbitraje(List<Fila> filas) {
        StringBuilder cuerpo = new StringBuilder();
        BigDecimal total = cero();
        int numero = 1;
        for (Fila fila : filas) {
            cuerpo.append("<tr>");
            identidad(cuerpo, fila, numero++);
            celda(cuerpo, fila.arbitraje);
            cuerpo.append("</tr>");
            total = total.add(fila.arbitraje);
        }
        cuerpo.append("<tr class=\"total\"><td colspan=\"5\">Total</td>");
        celda(cuerpo, total);
        cuerpo.append("</tr>");
        return tabla("COBRO DE ARBITRAJE",
                "<th class=\"numero\">N°</th><th>Hora</th><th>Categoría</th><th>Jornada</th><th>Partido</th><th class=\"monto\">Arbitraje</th>",
                cuerpo.toString(), filas.size());
    }

    private String tablaTarjetas(List<Fila> filas) {
        StringBuilder cuerpo = new StringBuilder();
        BigDecimal amarillas = cero();
        BigDecimal rojas = cero();
        int numero = 1;
        for (Fila fila : filas) {
            BigDecimal total = fila.amarillas.add(fila.rojas);
            cuerpo.append("<tr>");
            identidad(cuerpo, fila, numero++);
            celda(cuerpo, fila.amarillas);
            celda(cuerpo, fila.rojas);
            celda(cuerpo, total);
            cuerpo.append("</tr>");
            amarillas = amarillas.add(fila.amarillas);
            rojas = rojas.add(fila.rojas);
        }
        cuerpo.append("<tr class=\"total\"><td colspan=\"5\">Total</td>");
        celda(cuerpo, amarillas);
        celda(cuerpo, rojas);
        celda(cuerpo, amarillas.add(rojas));
        cuerpo.append("</tr>");
        return tabla("COBRO DE TARJETAS",
                "<th class=\"numero\">N°</th><th>Hora</th><th>Categoría</th><th>Jornada</th><th>Partido</th>"
                        + "<th class=\"monto\">Amarillas</th><th class=\"monto\">Rojas</th><th class=\"monto\">Total</th>",
                cuerpo.toString(), filas.size());
    }

    private String tablaSuspensiones(List<Fila> filas) {
        StringBuilder cuerpo = new StringBuilder();
        BigDecimal total = cero();
        int numero = 1;
        for (Fila fila : filas) {
            cuerpo.append("<tr>");
            identidad(cuerpo, fila, numero++);
            celda(cuerpo, fila.suspensiones);
            cuerpo.append("</tr>");
            total = total.add(fila.suspensiones);
        }
        cuerpo.append("<tr class=\"total\"><td colspan=\"5\">Total</td>");
        celda(cuerpo, total);
        cuerpo.append("</tr>");
        return tabla("COBRO DE SANCIONES",
                "<th class=\"numero\">N°</th><th>Hora</th><th>Categoría</th><th>Jornada</th><th>Partido</th><th class=\"monto\">Sanciones</th>",
                cuerpo.toString(), filas.size());
    }

    private String tablaResumen(List<Fila> filas) {
        StringBuilder cuerpo = new StringBuilder();
        BigDecimal arbitraje = cero();
        BigDecimal tarjetas = cero();
        BigDecimal suspensiones = cero();
        BigDecimal efectivo = cero();
        BigDecimal transferencia = cero();
        int numero = 1;
        for (Fila fila : filas) {
            BigDecimal tarjetasFila = fila.amarillas.add(fila.rojas);
            BigDecimal total = fila.arbitraje.add(tarjetasFila).add(fila.suspensiones);
            cuerpo.append("<tr>");
            identidad(cuerpo, fila, numero++);
            celda(cuerpo, fila.arbitraje);
            celda(cuerpo, tarjetasFila);
            celda(cuerpo, fila.suspensiones);
            celda(cuerpo, total);
            celdaCobrado(cuerpo, fila.efectivo);
            celdaCobrado(cuerpo, fila.transferencia);
            celdaCobrado(cuerpo, fila.efectivo.add(fila.transferencia));
            cuerpo.append("</tr>");
            arbitraje = arbitraje.add(fila.arbitraje);
            tarjetas = tarjetas.add(tarjetasFila);
            suspensiones = suspensiones.add(fila.suspensiones);
            efectivo = efectivo.add(fila.efectivo);
            transferencia = transferencia.add(fila.transferencia);
        }
        cuerpo.append("<tr class=\"total\"><td colspan=\"5\">Total</td>");
        celda(cuerpo, arbitraje);
        celda(cuerpo, tarjetas);
        celda(cuerpo, suspensiones);
        celda(cuerpo, arbitraje.add(tarjetas).add(suspensiones));
        celdaCobrado(cuerpo, efectivo);
        celdaCobrado(cuerpo, transferencia);
        celdaCobrado(cuerpo, efectivo.add(transferencia));
        cuerpo.append("</tr>");
        return tabla("RESUMEN",
                "<th class=\"numero\">N°</th><th>Hora</th><th>Categoría</th><th>Jornada</th><th>Partido</th>"
                        + "<th class=\"monto\">Arbitraje</th><th class=\"monto\">Tarjetas</th><th class=\"monto\">Sanciones</th>"
                        + "<th class=\"monto\">Total</th><th class=\"monto cobrado\">Cobro real</th>"
                        + "<th class=\"monto cobrado\">Transferencia</th><th class=\"monto cobrado\">Total</th>",
                cuerpo.toString(), filas.size());
    }

    private String tabla(String titulo, String columnas, String cuerpo, int filas) {
        String clase = filas + 1 > FILAS_EN_HOJA ? "bloque salta" : "bloque";
        return "<div class=\"" + clase + "\"><h2>" + esc(titulo) + "</h2><table><thead><tr>" + columnas
                + "</tr></thead><tbody>" + cuerpo + "</tbody></table></div>";
    }

    private void identidad(StringBuilder html, Fila fila, int numero) {
        html.append("<td class=\"numero\">").append(numero).append("</td>");
        html.append("<td>").append(esc(fila.hora == null ? "Sin hora" : fila.hora)).append("</td>");
        html.append("<td>").append(esc(fila.categoria)).append("</td>");
        html.append("<td>").append(esc(fila.jornada)).append("</td>");
        html.append("<td>").append(esc(fila.partido)).append("</td>");
    }

    private void celda(StringBuilder html, BigDecimal valor) {
        html.append("<td class=\"monto\">").append(dinero(valor)).append("</td>");
    }

    private void celdaCobrado(StringBuilder html, BigDecimal valor) {
        html.append("<td class=\"monto cobrado\">").append(dinero(valor)).append("</td>");
    }

    private Fila fila(String hora, String categoria, String jornada, String partido, Montos montos) {
        Montos origen = montos == null ? new Montos() : montos;
        return new Fila(hora, categoria, jornada, partido, origen.arbitraje, origen.amarillas, origen.rojas,
                origen.suspensiones, origen.efectivo, origen.transferencia);
    }

    private Montos sumar(Montos izquierda, Montos derecha) {
        Montos total = new Montos();
        acumular(total, izquierda);
        acumular(total, derecha);
        return total;
    }

    private void acumular(Montos destino, Montos origen) {
        if (origen == null) {
            return;
        }
        destino.arbitraje = destino.arbitraje.add(origen.arbitraje);
        destino.amarillas = destino.amarillas.add(origen.amarillas);
        destino.rojas = destino.rojas.add(origen.rojas);
        destino.suspensiones = destino.suspensiones.add(origen.suspensiones);
        destino.efectivo = destino.efectivo.add(origen.efectivo);
        destino.transferencia = destino.transferencia.add(origen.transferencia);
    }

    private String llave(UUID partido, UUID equipo) {
        return partido + ":" + equipo;
    }

    private Tarjeta cercano(UUID ligaId, boolean amarillo, UUID excepto) {
        Tarjeta mejor = null;
        int distancia = Integer.MAX_VALUE;
        int objetivoR = amarillo ? AMARILLO_R : ROJO_R;
        int objetivoG = amarillo ? AMARILLO_G : ROJO_G;
        int objetivoB = amarillo ? AMARILLO_B : ROJO_B;
        for (Tarjeta tarjeta : catalogo.buscar(ligaId, "", "ACTIVO")) {
            if (excepto != null && excepto.equals(tarjeta.getId())) {
                continue;
            }
            int actual = distancia(tarjeta.getColor(), objetivoR, objetivoG, objetivoB);
            if (actual < distancia) {
                distancia = actual;
                mejor = tarjeta;
            }
        }
        return distancia == Integer.MAX_VALUE ? null : mejor;
    }

    private UUID idDe(Tarjeta tarjeta) {
        return tarjeta == null ? null : tarjeta.getId();
    }

    private BigDecimal costoDe(Tarjeta tarjeta) {
        if (tarjeta == null || tarjeta.getCosto() == null) {
            return cero();
        }
        return tarjeta.getCosto().setScale(2, RoundingMode.HALF_UP);
    }

    private int distancia(String color, int rojo, int verde, int azul) {
        if (color == null || !color.matches("#[0-9A-Fa-f]{6}")) {
            return Integer.MAX_VALUE;
        }
        int valor = Integer.parseInt(color.substring(1), 16);
        int dr = ((valor >> 16) & 255) - rojo;
        int dg = ((valor >> 8) & 255) - verde;
        int db = (valor & 255) - azul;
        return dr * dr + dg * dg + db * db;
    }

    private String documento(League liga, String subtitulo, String cuerpo) {
        String logo = "";
        if (liga.getLogo() != null && liga.getLogo().length > 0) {
            String tipo = liga.getLogoContentType() == null ? "image/png" : liga.getLogoContentType();
            logo = "<img class=\"logo\" src=\"data:" + tipo + ";base64,"
                    + Base64.getEncoder().encodeToString(liga.getLogo()) + "\" alt=\"\"/>";
        }
        return "<html><head><meta charset=\"utf-8\"/><style>"
                + "@page { size: 297mm 210mm; margin: 10mm 8mm 10mm; @bottom-center { content: counter(page); font-size: 9px; } }"
                + "body { font-family: sans-serif; font-size: 9px; color: #163a5f; }"
                + ".cabeza { text-align: center; margin-bottom: 12px; }"
                + ".logo { height: 58px; }"
                + "h1 { font-size: 16px; margin: 6px 0 0; }"
                + "h2 { font-size: 13px; margin: 14px 0 6px; page-break-after: avoid; }"
                + ".bloque { page-break-inside: avoid; }"
                + ".bloque.salta { page-break-before: always; page-break-inside: auto; }"
                + "p.sub { margin: 2px 0 0; font-weight: 700; }"
                + "p.generado { margin: 2px 0 0; font-size: 9px; }"
                + "p.vacio { font-weight: 700; }"
                + "table { width: 100%; border-collapse: collapse; margin: 0 0 8px; page-break-inside: avoid; }"
                + ".bloque.salta table { page-break-inside: auto; }"
                + "thead { display: table-header-group; }"
                + "tr { page-break-inside: avoid; }"
                + "th, td { border: 1px solid #163a5f; padding: 3px 4px; vertical-align: top; }"
                + "th { background: #163a5f; color: white; }"
                + "td.monto, th.monto { text-align: right; white-space: nowrap; }"
                + "td.numero, th.numero { text-align: center; width: 8mm; }"
                + "tr.total td { font-weight: 700; background: #163a5f; color: white; }"
                + "th.cobrado, tr.total td.cobrado { background: #1f8a4c; color: white; }"
                + "td.cobrado { color: #1f8a4c; font-weight: 700; }"
                + "</style></head><body><div class=\"cabeza\">" + logo
                + "<h1>" + esc(liga.getName()) + "</h1>"
                + "<p class=\"sub\">COBROS</p>"
                + "<p class=\"sub\">" + esc(subtitulo) + "</p>"
                + "<p class=\"generado\">" + ZonedDateTime.now(ZONA).format(GENERADO) + "</p></div>"
                + cuerpo + "</body></html>";
    }

    private String textoHora(LocalTime hora) {
        if (hora == null) {
            return null;
        }
        return String.format("%02d:%02d", hora.getHour(), hora.getMinute());
    }

    private BigDecimal cero() {
        return BigDecimal.ZERO.setScale(2);
    }

    private BigDecimal monto(BigDecimal valor) {
        if (valor == null) {
            return cero();
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private String dinero(BigDecimal valor) {
        return monto(valor).toPlainString();
    }

    private String esc(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void assertRead(UUID leagueId) {
        AppUser user = users.findWithMembershipsByUsername(
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        boolean miembro = user.isMaster() || user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId));
        if (!miembro) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta liga");
        }
    }

    private static final class Montos {
        private BigDecimal arbitraje = BigDecimal.ZERO.setScale(2);
        private BigDecimal amarillas = BigDecimal.ZERO.setScale(2);
        private BigDecimal rojas = BigDecimal.ZERO.setScale(2);
        private BigDecimal suspensiones = BigDecimal.ZERO.setScale(2);
        private BigDecimal efectivo = BigDecimal.ZERO.setScale(2);
        private BigDecimal transferencia = BigDecimal.ZERO.setScale(2);
    }

    private static final class Fila {
        private final String hora;
        private final String categoria;
        private final String jornada;
        private final String partido;
        private final BigDecimal arbitraje;
        private final BigDecimal amarillas;
        private final BigDecimal rojas;
        private final BigDecimal suspensiones;
        private final BigDecimal efectivo;
        private final BigDecimal transferencia;

        private Fila(String hora, String categoria, String jornada, String partido,
                     BigDecimal arbitraje, BigDecimal amarillas, BigDecimal rojas, BigDecimal suspensiones,
                     BigDecimal efectivo, BigDecimal transferencia) {
            this.hora = hora;
            this.categoria = categoria;
            this.jornada = jornada;
            this.partido = partido;
            this.arbitraje = arbitraje;
            this.amarillas = amarillas;
            this.rojas = rojas;
            this.suspensiones = suspensiones;
            this.efectivo = efectivo;
            this.transferencia = transferencia;
        }
    }

    private static final class Preparado {
        private final League liga;
        private final String subtitulo;
        private final List<Fila> filas;

        private Preparado(League liga, String subtitulo, List<Fila> filas) {
            this.liga = liga;
            this.subtitulo = subtitulo;
            this.filas = filas;
        }
    }

    public static final class CobrosVista {
        private final List<FilaCobroVista> filas;
        private final BigDecimal arbitraje;
        private final BigDecimal tarjetas;
        private final BigDecimal suspensiones;
        private final BigDecimal total;
        private final BigDecimal efectivo;
        private final BigDecimal transferencia;
        private final BigDecimal totalCobrado;

        private CobrosVista(List<FilaCobroVista> filas, BigDecimal arbitraje, BigDecimal tarjetas,
                            BigDecimal suspensiones, BigDecimal total, BigDecimal efectivo,
                            BigDecimal transferencia, BigDecimal totalCobrado) {
            this.filas = filas;
            this.arbitraje = arbitraje;
            this.tarjetas = tarjetas;
            this.suspensiones = suspensiones;
            this.total = total;
            this.efectivo = efectivo;
            this.transferencia = transferencia;
            this.totalCobrado = totalCobrado;
        }

        public List<FilaCobroVista> getFilas() {
            return filas;
        }

        public BigDecimal getArbitraje() {
            return arbitraje;
        }

        public BigDecimal getTarjetas() {
            return tarjetas;
        }

        public BigDecimal getSuspensiones() {
            return suspensiones;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public BigDecimal getEfectivo() {
            return efectivo;
        }

        public BigDecimal getTransferencia() {
            return transferencia;
        }

        public BigDecimal getTotalCobrado() {
            return totalCobrado;
        }
    }

    public static final class FilaCobroVista {
        private final int numero;
        private final String hora;
        private final String categoria;
        private final String jornada;
        private final String partido;
        private final BigDecimal arbitraje;
        private final BigDecimal tarjetas;
        private final BigDecimal suspensiones;
        private final BigDecimal total;
        private final BigDecimal efectivo;
        private final BigDecimal transferencia;
        private final BigDecimal totalCobrado;

        private FilaCobroVista(int numero, String hora, String categoria, String jornada, String partido,
                               BigDecimal arbitraje, BigDecimal tarjetas, BigDecimal suspensiones, BigDecimal total,
                               BigDecimal efectivo, BigDecimal transferencia, BigDecimal totalCobrado) {
            this.numero = numero;
            this.hora = hora;
            this.categoria = categoria;
            this.jornada = jornada;
            this.partido = partido;
            this.arbitraje = arbitraje;
            this.tarjetas = tarjetas;
            this.suspensiones = suspensiones;
            this.total = total;
            this.efectivo = efectivo;
            this.transferencia = transferencia;
            this.totalCobrado = totalCobrado;
        }

        public int getNumero() {
            return numero;
        }

        public String getHora() {
            return hora;
        }

        public String getCategoria() {
            return categoria;
        }

        public String getJornada() {
            return jornada;
        }

        public String getPartido() {
            return partido;
        }

        public BigDecimal getArbitraje() {
            return arbitraje;
        }

        public BigDecimal getTarjetas() {
            return tarjetas;
        }

        public BigDecimal getSuspensiones() {
            return suspensiones;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public BigDecimal getEfectivo() {
            return efectivo;
        }

        public BigDecimal getTransferencia() {
            return transferencia;
        }

        public BigDecimal getTotalCobrado() {
            return totalCobrado;
        }
    }
}
