package com.away.core.competition;

import com.away.core.auth.AppUser;
import com.away.core.auth.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ResultadoService {

    private final EditionRepository editions;
    private final CategoryRepository categories;
    private final JornadaRepository jornadas;
    private final PartidoRepository partidos;
    private final CanchaRepository canchas;
    private final TeamRepository teams;
    private final AppUserRepository users;
    private final ArbitroRepository arbitros;
    private final PartidoArbitroRepository partidosArbitros;
    private final GolJugadorRepository golesJugadores;
    private final TarjetaJugadorRepository tarjetasJugadores;
    private final SancionJugadorRepository sancionesJugador;
    private final PartidoSancionRepository partidosSanciones;
    private final PartidoSancionDetalleRepository partidosSancionesDetalle;
    private final TeamEntryRepository entradas;
    private final PlayerRepository jugadores;
    private final PartidoCobroRepository cobros;
    private final CierreJornadaService cierres;
    private final ClasificacionService clasificacion;
    private final EtiquetaCruceService etiquetas;

    public ResultadoService(EditionRepository editions, CategoryRepository categories, JornadaRepository jornadas,
                            PartidoRepository partidos, CanchaRepository canchas, TeamRepository teams,
                            AppUserRepository users, ArbitroRepository arbitros, PartidoArbitroRepository partidosArbitros,
                            GolJugadorRepository golesJugadores, TarjetaJugadorRepository tarjetasJugadores,
                            SancionJugadorRepository sancionesJugador, PartidoSancionRepository partidosSanciones,
                            PartidoSancionDetalleRepository partidosSancionesDetalle,
                            TeamEntryRepository entradas, PlayerRepository jugadores, PartidoCobroRepository cobros,
                            CierreJornadaService cierres, ClasificacionService clasificacion,
                            EtiquetaCruceService etiquetas) {
        this.clasificacion = clasificacion;
        this.etiquetas = etiquetas;
        this.editions = editions;
        this.categories = categories;
        this.jornadas = jornadas;
        this.partidos = partidos;
        this.canchas = canchas;
        this.teams = teams;
        this.users = users;
        this.arbitros = arbitros;
        this.partidosArbitros = partidosArbitros;
        this.golesJugadores = golesJugadores;
        this.tarjetasJugadores = tarjetasJugadores;
        this.sancionesJugador = sancionesJugador;
        this.partidosSanciones = partidosSanciones;
        this.partidosSancionesDetalle = partidosSancionesDetalle;
        this.entradas = entradas;
        this.jugadores = jugadores;
        this.cobros = cobros;
        this.cierres = cierres;
    }

    @Transactional(readOnly = true)
    public ResultadoViews.ResultadoFechaView fechaCercana(UUID editionId, UUID categoryId) {
        Edition edition = edition(editionId);
        assertRead(edition.getLeague().getId());
        validarCategoria(edition, categoryId);
        LocalDate hoy = LocalDate.now();
        LocalDate mejor = null;
        long distancia = Long.MAX_VALUE;
        for (LocalDate dia : fechasDe(edition.getId(), categoryId)) {
            long actual = Math.abs(ChronoUnit.DAYS.between(hoy, dia));
            if (mejor == null || actual < distancia || (actual == distancia && dia.isAfter(mejor))) {
                mejor = dia;
                distancia = actual;
            }
        }
        return new ResultadoViews.ResultadoFechaView(mejor);
    }

    @Transactional(readOnly = true)
    public ResultadoViews.ResultadoFechaView fechaAnterior(UUID editionId, UUID categoryId, LocalDate desde) {
        return new ResultadoViews.ResultadoFechaView(vecina(editionId, categoryId, desde, false));
    }

    @Transactional(readOnly = true)
    public ResultadoViews.ResultadoFechaView proximaFecha(UUID editionId, UUID categoryId, LocalDate desde) {
        return new ResultadoViews.ResultadoFechaView(vecina(editionId, categoryId, desde, true));
    }

    @Transactional(readOnly = true)
    public ResultadoViews.ResultadoPanelView listar(UUID editionId, UUID categoryId, LocalDate fecha) {
        Edition edition = edition(editionId);
        assertRead(edition.getLeague().getId());
        validarCategoria(edition, categoryId);
        List<Partido> delDia = partidosDe(edition.getId(), categoryId, fecha);
        Contexto contexto = contextoDe(edition, delDia);
        List<ResultadoViews.ResultadoPartidoView> filas = new ArrayList<>();
        cargarCobros(delDia, contexto);
        marcarGolesJugador(delDia, contexto);
        marcarArbitros(delDia, contexto);
        Map<UUID, String> ordenCancha = new HashMap<>();
        for (Partido partido : delDia) {
            filas.add(vista(partido, contexto));
            String descripcion = "";
            if (partido.getIdCancha() != null) {
                descripcion = contexto.descripcionCancha.getOrDefault(partido.getIdCancha(), "");
            }
            ordenCancha.put(partido.getId(), descripcion);
        }
        filas.sort(Comparator.comparing((ResultadoViews.ResultadoPartidoView fila) -> fila.getHora() == null ? "" : fila.getHora())
                .thenComparing(fila -> ordenCancha.getOrDefault(fila.getId(), ""), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ResultadoViews.ResultadoPartidoView::getCategoryName)
                .thenComparing(ResultadoViews.ResultadoPartidoView::getOrden));
        boolean cerrada = categoryId != null && fecha != null && cierres.fechaCerrada(categoryId, fecha);
        return new ResultadoViews.ResultadoPanelView(LocalDate.now(), filas, cerrada);
    }

    @Transactional
    public boolean cerrarJornada(UUID editionId, UUID categoryId, LocalDate fecha) {
        return cierres.cerrar(editionId, categoryId, fecha);
    }

    @Transactional
    public boolean abrirJornada(UUID editionId, UUID categoryId, LocalDate fecha) {
        return cierres.abrir(editionId, categoryId, fecha);
    }

    @Transactional
    public ResultadoViews.ResultadoPartidoView guardar(UUID id, ResultadoViews.ResultadoGuardarRequest request) {
        Partido partido = partidos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El partido no existe"));
        if (!"ACTIVO".equals(partido.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El partido no está activo");
        }
        Category categoria = categories.findById(partido.getIdCategoria())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe"));
        assertMarcador(categoria.getEdition().getLeague().getId(), partido);
        if (!equiposDefinidos(partido, nombresClasificacion(partido.getIdCategoria()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El partido todavía no tiene los dos equipos");
        }
        partido.setGolesLocal(goles(request.getGolesLocal(), "local"));
        partido.setGolesVisita(goles(request.getGolesVisita(), "visita"));
        if (!empate(partido)) {
            partido.setPenalesLocal(null);
            partido.setPenalesVisita(null);
        }
        partido.setFechaModificacion(OffsetDateTime.now());
        partido.setUsuarioModificacion(usuario());
        partidos.save(partido);
        Edition edition = categoria.getEdition();
        Contexto contexto = contexto(edition, null);
        return vista(partido, contexto);
    }

    private LocalDate vecina(UUID editionId, UUID categoryId, LocalDate desde, boolean siguiente) {
        Edition edition = edition(editionId);
        assertRead(edition.getLeague().getId());
        validarCategoria(edition, categoryId);
        LocalDate elegida = null;
        for (LocalDate dia : fechasDe(edition.getId(), categoryId)) {
            if (desde != null && (siguiente ? !dia.isAfter(desde) : !dia.isBefore(desde))) {
                continue;
            }
            if (elegida == null || (siguiente ? dia.isBefore(elegida) : dia.isAfter(elegida))) {
                elegida = dia;
            }
        }
        if (elegida == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    siguiente ? "No hay otra fecha de partidos" : "No hay una fecha anterior de partidos");
        }
        return elegida;
    }

    private List<LocalDate> fechasDe(UUID editionId, UUID categoryId) {
        if (categoryId == null) {
            return partidos.fechasParaResultados(editionId);
        }
        return partidos.fechasParaResultadosPorCategoria(editionId, categoryId);
    }

    private List<Partido> partidosDe(UUID editionId, UUID categoryId, LocalDate fecha) {
        if (categoryId == null && fecha == null) {
            return partidos.buscarParaResultados(editionId);
        }
        if (categoryId == null) {
            return partidos.buscarParaResultadosPorFecha(editionId, fecha);
        }
        if (fecha == null) {
            return partidos.buscarParaResultadosPorCategoria(editionId, categoryId);
        }
        return partidos.buscarParaResultadosPorCategoriaYFecha(editionId, categoryId, fecha);
    }

    private void validarCategoria(Edition edition, UUID categoryId) {
        if (categoryId == null) {
            return;
        }
        Category categoria = categories.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe"));
        if (!edition.getId().equals(categoria.getEdition().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría no pertenece a esta edición");
        }
    }

    private Contexto contextoDe(Edition edition, List<Partido> delDia) {
        Contexto contexto = new Contexto();
        contexto.partidos.addAll(delDia);
        Set<UUID> categorias = new HashSet<>();
        Set<UUID> jornadaIds = new HashSet<>();
        for (Partido partido : delDia) {
            categorias.add(partido.getIdCategoria());
            jornadaIds.add(partido.getIdJornada());
        }
        for (Category categoria : categories.findAllById(categorias)) {
            contexto.porCategoria.put(categoria.getId(), categoria);
            contexto.categoriasEdicion.add(categoria.getId());
        }
        for (Jornada jornada : jornadas.findAllById(jornadaIds)) {
            contexto.porJornada.put(jornada.getId(), jornada);
        }
        for (Cancha cancha : canchas.buscar(edition.getLeague().getId(), "", "")) {
            contexto.porCancha.put(cancha.getId(), nombreCancha(cancha));
            contexto.descripcionCancha.put(cancha.getId(),
                    cancha.getDescripcion() == null ? "" : cancha.getDescripcion());
        }
        return contexto;
    }

    private Set<LocalDate> fechas(Contexto contexto) {
        Set<LocalDate> dias = new HashSet<>();
        for (Partido partido : contexto.partidos) {
            LocalDate dia = fechaEfectiva(partido, contexto);
            if (dia != null) {
                dias.add(dia);
            }
        }
        return dias;
    }

    private ResultadoViews.ResultadoPartidoView vista(Partido partido, Contexto contexto) {
        Jornada jornada = contexto.porJornada.get(partido.getIdJornada());
        Category categoria = contexto.porCategoria.get(partido.getIdCategoria());
        String cancha = partido.getIdCancha() == null ? null : contexto.porCancha.get(partido.getIdCancha());
        Map<UUID, String[]> nombres = contexto.nombresClasificacion.computeIfAbsent(partido.getIdCategoria(),
                this::nombresClasificacion);
        return new ResultadoViews.ResultadoPartidoView(
                partido.getId(),
                categoria == null ? "" : categoria.getName(),
                jornada == null ? 0 : jornada.getNumero(),
                jornada == null ? "" : jornada.getNombre(),
                cancha,
                fechaEfectiva(partido, contexto),
                textoHora(partido.getHora()),
                nombreVisible(partido, true, contexto, nombres),
                nombreVisible(partido, false, contexto, nombres),
                partido.getGolesLocal(),
                partido.getGolesVisita(),
                equiposDefinidos(partido, nombres),
                partido.getOrden(),
                cobrado(partido, contexto),
                jornada != null && "CERRADA".equals(jornada.getEstadoCierre()),
                tieneGolesJugador(partido, contexto),
                tieneArbitro(partido, contexto),
                arbitroNoPito(partido, contexto),
                equiposCobrados(partido, contexto),
                partido.getIdCruce() != null,
                partido.getPenalesLocal(),
                partido.getPenalesVisita());
    }

    private void marcarGolesJugador(List<Partido> delDia, Contexto contexto) {
        List<UUID> ids = new ArrayList<>();
        for (Partido partido : delDia) {
            ids.add(partido.getId());
        }
        contexto.golesListos = true;
        if (ids.isEmpty()) {
            return;
        }
        contexto.conGoles.addAll(golesJugadores.partidosConGoles(ids));
    }

    private boolean tieneGolesJugador(Partido partido, Contexto contexto) {
        if (!contexto.golesListos) {
            marcarGolesJugador(java.util.Collections.singletonList(partido), contexto);
        }
        return contexto.conGoles.contains(partido.getId());
    }

    private void marcarArbitros(List<Partido> delDia, Contexto contexto) {
        List<UUID> ids = new ArrayList<>();
        for (Partido partido : delDia) {
            ids.add(partido.getId());
        }
        contexto.arbitrosListos = true;
        if (ids.isEmpty()) {
            return;
        }
        for (PartidoArbitro asignado : partidosArbitros.activosDePartidos(ids)) {
            contexto.conArbitro.add(asignado.getIdPartido());
            if (!asignado.isPito()) {
                contexto.arbitroNoPito.add(asignado.getIdPartido());
            }
        }
    }

    private boolean tieneArbitro(Partido partido, Contexto contexto) {
        if (!contexto.arbitrosListos) {
            marcarArbitros(java.util.Collections.singletonList(partido), contexto);
        }
        return contexto.conArbitro.contains(partido.getId());
    }

    private boolean arbitroNoPito(Partido partido, Contexto contexto) {
        if (!contexto.arbitrosListos) {
            marcarArbitros(java.util.Collections.singletonList(partido), contexto);
        }
        return contexto.arbitroNoPito.contains(partido.getId());
    }

    private void cargarCobros(List<Partido> delDia, Contexto contexto) {
        List<UUID> ids = new ArrayList<>();
        for (Partido partido : delDia) {
            ids.add(partido.getId());
            contexto.cobrado.put(partido.getId(), BigDecimal.ZERO.setScale(2));
        }
        if (ids.isEmpty()) {
            return;
        }
        for (PartidoCobro cobro : cobros.activosDePartidos(ids)) {
            BigDecimal suma = contexto.cobrado.get(cobro.getIdPartido());
            suma = suma.add(monto(cobro.getValorCobroEfectivo())).add(monto(cobro.getValorCobroTransferencia()));
            contexto.cobrado.put(cobro.getIdPartido(), suma);
            contexto.equiposCobrados.computeIfAbsent(cobro.getIdPartido(), id -> new HashSet<>()).add(cobro.getIdEquipo());
        }
    }

    private int equiposCobrados(Partido partido, Contexto contexto) {
        if (!contexto.cobrado.containsKey(partido.getId())) {
            cargarCobros(java.util.Collections.singletonList(partido), contexto);
        }
        Set<UUID> equipos = contexto.equiposCobrados.get(partido.getId());
        return equipos == null ? 0 : equipos.size();
    }

    private BigDecimal cobrado(Partido partido, Contexto contexto) {
        if (!contexto.cobrado.containsKey(partido.getId())) {
            cargarCobros(List.of(partido), contexto);
        }
        return contexto.cobrado.get(partido.getId());
    }

    private BigDecimal monto(BigDecimal valor) {
        return valor == null ? BigDecimal.ZERO.setScale(2) : valor;
    }

    private Map<UUID, String[]> nombresClasificacion(UUID categoryId) {
        if (categoryId == null) {
            return Map.of();
        }
        Category categoria = categories.findById(categoryId).orElse(null);
        if (categoria == null || categoria.getEdition() == null) {
            return Map.of();
        }
        return clasificacion.nombresPorCruce(categoria.getEdition().getId(), categoryId);
    }

    private boolean vuelta(Partido partido) {
        Jornada jornada = jornadas.findById(partido.getIdJornada()).orElse(null);
        return jornada != null && jornada.getNombre() != null && jornada.getNombre().endsWith(" VUELTA");
    }

    private UUID equipoDelLado(Partido partido, boolean local) {
        UUID equipoId = local ? partido.getIdEquipoLocal() : partido.getIdEquipoVisita();
        if (equipoId != null || partido.getIdCruce() == null) {
            return equipoId;
        }
        Category categoria = categories.findById(partido.getIdCategoria()).orElse(null);
        if (categoria == null || categoria.getEdition() == null) {
            return null;
        }
        UUID[] lados = clasificacion.equiposPorCruce(categoria.getEdition().getId(), partido.getIdCategoria())
                .get(partido.getIdCruce());
        if (lados == null) {
            return null;
        }
        boolean ladoCruce = vuelta(partido) ? !local : local;
        return ladoCruce ? lados[0] : lados[1];
    }

    private Set<UUID> equiposDelPartido(Partido partido) {
        Set<UUID> equipos = new HashSet<>();
        UUID local = equipoDelLado(partido, true);
        UUID visita = equipoDelLado(partido, false);
        if (local != null) {
            equipos.add(local);
        }
        if (visita != null) {
            equipos.add(visita);
        }
        return equipos;
    }

    private String nombreClasificado(Partido partido, boolean local, Map<UUID, String[]> nombres) {
        UUID equipoId = local ? partido.getIdEquipoLocal() : partido.getIdEquipoVisita();
        if (equipoId != null || partido.getIdCruce() == null) {
            return null;
        }
        String[] lados = nombres.get(partido.getIdCruce());
        if (lados == null) {
            return null;
        }
        boolean ladoCruce = vuelta(partido) ? !local : local;
        String nombre = ladoCruce ? lados[0] : lados[1];
        return nombre == null || nombre.isBlank() ? null : nombre;
    }

    private String nombreVisible(Partido partido, boolean local, Contexto contexto, Map<UUID, String[]> nombres) {
        String clasificado = nombreClasificado(partido, local, nombres);
        if (clasificado != null) {
            return clasificado;
        }
        UUID equipoId = local ? partido.getIdEquipoLocal() : partido.getIdEquipoVisita();
        if (equipoId == null) {
            String etiqueta = etiquetas.etiquetaPendiente(partido, local);
            if (etiqueta != null) {
                return etiqueta;
            }
        }
        return nombre(equipoId, contexto);
    }

    private String nombreDetalle(Partido partido, boolean local, String clasificado) {
        if (clasificado != null) {
            return clasificado;
        }
        UUID equipoId = local ? partido.getIdEquipoLocal() : partido.getIdEquipoVisita();
        if (equipoId == null) {
            String etiqueta = etiquetas.etiquetaPendiente(partido, local);
            if (etiqueta != null) {
                return etiqueta;
            }
        }
        return nombreEquipo(equipoId);
    }

    private boolean ladoDefinido(Partido partido, boolean local, Map<UUID, String[]> nombres) {
        UUID equipoId = local ? partido.getIdEquipoLocal() : partido.getIdEquipoVisita();
        return equipoId != null || nombreClasificado(partido, local, nombres) != null;
    }

    private boolean equiposDefinidos(Partido partido, Map<UUID, String[]> nombres) {
        return ladoDefinido(partido, true, nombres) && ladoDefinido(partido, false, nombres);
    }

    private String nombre(UUID equipoId, Contexto contexto) {
        if (equipoId == null) {
            return "Por definir";
        }
        Team equipo = contexto.porEquipo.get(equipoId);
        if (equipo == null && !contexto.porEquipo.containsKey(equipoId)) {
            equipo = teams.findById(equipoId).orElse(null);
            contexto.porEquipo.put(equipoId, equipo);
        }
        return equipo == null ? "Por definir" : equipo.getName();
    }

    private Integer goles(Integer valor, String lado) {
        if (valor == null) {
            return null;
        }
        if (valor < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los goles de " + lado + " deben ser cero o más");
        }
        return valor;
    }

    private String textoHora(LocalTime hora) {
        if (hora == null) {
            return null;
        }
        return String.format("%02d:%02d", hora.getHour(), hora.getMinute());
    }

    private LocalDate fechaEfectiva(Partido partido, Contexto contexto) {
        if (partido.getFecha() != null) {
            return partido.getFecha();
        }
        Jornada jornada = contexto.porJornada.get(partido.getIdJornada());
        return jornada == null ? null : jornada.getFecha();
    }

    @Transactional(readOnly = true)
    public ResultadoViews.PenalesView penales(UUID partidoId) {
        Partido partido = partidoActivo(partidoId);
        Category categoria = categoria(partido);
        assertRead(categoria.getEdition().getLeague().getId());
        return vistaPenales(partido, categoria);
    }

    @Transactional
    public ResultadoViews.PenalesView guardarPenales(UUID partidoId, ResultadoViews.PenalesGuardarRequest request) {
        Partido partido = partidoActivo(partidoId);
        Category categoria = categoria(partido);
        if (partido.getIdCruce() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Los penales solo se registran en partidos de eliminación directa");
        }
        assertMarcador(categoria.getEdition().getLeague().getId(), partido);
        if (!equiposDefinidos(partido, nombresClasificacion(partido.getIdCategoria()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El partido todavía no tiene los dos equipos");
        }
        if (!empate(partido)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Los penales solo se registran cuando el resultado es un empate");
        }
        Integer local = request == null ? null : request.getPenalesLocal();
        Integer visita = request == null ? null : request.getPenalesVisita();
        if ((local == null) != (visita == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe ingresar los penales de los dos equipos");
        }
        if (local != null && (local < 0 || visita < 0)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los penales deben ser cero o más");
        }
        if (local != null && local.equals(visita)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los penales deben definir un ganador");
        }
        partido.setPenalesLocal(local);
        partido.setPenalesVisita(visita);
        partido.setFechaModificacion(OffsetDateTime.now());
        partido.setUsuarioModificacion(usuario());
        partidos.save(partido);
        return vistaPenales(partido, categoria);
    }

    private boolean empate(Partido partido) {
        return partido.getGolesLocal() != null && partido.getGolesVisita() != null
                && partido.getGolesLocal().equals(partido.getGolesVisita());
    }

    private ResultadoViews.PenalesView vistaPenales(Partido partido, Category categoria) {
        Jornada jornada = jornadas.findById(partido.getIdJornada()).orElse(null);
        Map<UUID, String[]> nombres = nombresClasificacion(partido.getIdCategoria());
        String local = nombreClasificado(partido, true, nombres);
        String visita = nombreClasificado(partido, false, nombres);
        if (local == null) {
            UUID equipoId = partido.getIdEquipoLocal();
            local = equipoId == null ? etiquetas.etiquetaPendiente(partido, true) : null;
            if (local == null) {
                local = nombreEquipo(equipoId);
            }
        }
        if (visita == null) {
            UUID equipoId = partido.getIdEquipoVisita();
            visita = equipoId == null ? etiquetas.etiquetaPendiente(partido, false) : null;
            if (visita == null) {
                visita = nombreEquipo(equipoId);
            }
        }
        boolean editable = !cierres.jornadaCerrada(partido.getIdJornada())
                && puedeEditar(categoria.getEdition().getLeague().getId(), partido)
                && partido.getIdCruce() != null
                && empate(partido)
                && equiposDefinidos(partido, nombres);
        return new ResultadoViews.PenalesView(
                local,
                visita,
                jornada == null ? "" : jornada.getNombre(),
                partido.getFecha() != null ? partido.getFecha() : (jornada == null ? null : jornada.getFecha()),
                textoHora(partido.getHora()),
                partido.getIdCancha() == null ? null : canchas.findById(partido.getIdCancha()).map(ResultadoService::nombreCancha).orElse(null),
                partido.getGolesLocal(),
                partido.getGolesVisita(),
                partido.getPenalesLocal(),
                partido.getPenalesVisita(),
                editable);
    }

    @Transactional(readOnly = true)
    public ResultadoViews.DetalleView detalle(UUID partidoId) {
        Partido partido = partidoActivo(partidoId);
        Category categoria = categoria(partido);
        assertRead(categoria.getEdition().getLeague().getId());
        List<ResultadoViews.ArbitroOpcionView> opciones = new ArrayList<>();
        for (Arbitro arbitro : arbitros.buscar(categoria.getEdition().getLeague().getId(), "", "", "ACTIVO")) {
            opciones.add(new ResultadoViews.ArbitroOpcionView(arbitro.getId(), arbitro.getNombre(), arbitro.getFoto() != null));
        }
        List<ResultadoViews.ArbitroAsignadoView> asignados = new ArrayList<>();
        for (PartidoArbitro asignado : partidosArbitros.findByIdPartido(partido.getId())) {
            if (!"ACTIVO".equals(asignado.getEstado())) {
                continue;
            }
            asignados.add(new ResultadoViews.ArbitroAsignadoView(asignado.getIdArbitro(), asignado.isPito()));
        }
        List<ResultadoViews.GolCargadoView> goles = new ArrayList<>();
        for (GolJugador gol : golesJugadores.findByIdPartido(partido.getId())) {
            if (!"ACTIVO".equals(gol.getEstado())) {
                continue;
            }
            goles.add(new ResultadoViews.GolCargadoView(gol.getIdJugador(), gol.getCantidad()));
        }
        List<ResultadoViews.TarjetaCargadaView> tarjetas = new ArrayList<>();
        for (TarjetaJugador tarjeta : tarjetasJugadores.findByIdPartido(partido.getId())) {
            if (!"ACTIVO".equals(tarjeta.getEstado())) {
                continue;
            }
            tarjetas.add(new ResultadoViews.TarjetaCargadaView(
                    tarjeta.getIdJugador(), tarjeta.getAmarillas(), tarjeta.getRojas(), tarjeta.getObservacion()));
        }
        UUID ligaId = categoria.getEdition().getLeague().getId();
        List<ResultadoViews.SancionOpcionView> disponibles = new ArrayList<>();
        for (SancionJugador sancion : sancionesJugador.buscar(ligaId, "", "ACTIVO")) {
            disponibles.add(new ResultadoViews.SancionOpcionView(sancion.getId(), sancion.getDescripcion(), sancion.getCosto(), sancion.getEstado()));
        }
        List<ResultadoViews.SancionCargadaView> sanciones = new ArrayList<>();
        for (PartidoSancion cargada : partidosSanciones.findByIdPartido(partido.getId())) {
            if (!"ACTIVO".equals(cargada.getEstado())) {
                continue;
            }
            List<UUID> ids = new ArrayList<>();
            for (PartidoSancionDetalle detalleSancion : partidosSancionesDetalle.findByIdPartidoSancion(cargada.getId())) {
                if ("ACTIVO".equals(detalleSancion.getEstado())) {
                    ids.add(detalleSancion.getIdSancionJugador());
                }
            }
            sanciones.add(new ResultadoViews.SancionCargadaView(cargada.getIdJugador(), cargada.getObservacion(), ids));
        }
        Set<UUID> conocidas = new HashSet<>();
        for (ResultadoViews.SancionOpcionView opcion : disponibles) {
            conocidas.add(opcion.getId());
        }
        for (ResultadoViews.SancionCargadaView cargada : sanciones) {
            for (UUID sancionId : cargada.getSancionIds()) {
                if (!conocidas.add(sancionId)) {
                    continue;
                }
                sancionesJugador.findById(sancionId).ifPresent(sancion -> disponibles.add(
                        new ResultadoViews.SancionOpcionView(sancion.getId(), sancion.getDescripcion(), sancion.getCosto(), sancion.getEstado())));
            }
        }
        Jornada jornada = jornadas.findById(partido.getIdJornada()).orElse(null);
        Map<UUID, String[]> nombresDetalle = nombresClasificacion(partido.getIdCategoria());
        String localDetalle = nombreClasificado(partido, true, nombresDetalle);
        String visitaDetalle = nombreClasificado(partido, false, nombresDetalle);
        return new ResultadoViews.DetalleView(
                nombreDetalle(partido, true, localDetalle),
                nombreDetalle(partido, false, visitaDetalle),
                opcionEquipo(equipoDelLado(partido, true)),
                opcionEquipo(equipoDelLado(partido, false)),
                partido.getGolesLocal(),
                partido.getGolesVisita(),
                jornada == null ? "" : jornada.getNombre(),
                partido.getFecha() != null ? partido.getFecha() : (jornada == null ? null : jornada.getFecha()),
                textoHora(partido.getHora()),
                partido.getIdCancha() == null ? null : canchas.findById(partido.getIdCancha()).map(ResultadoService::nombreCancha).orElse(null),
                !cierres.jornadaCerrada(partido.getIdJornada()) && puedeEditar(ligaId, partido),
                opciones,
                asignados,
                goles,
                tarjetas,
                disponibles,
                sanciones);
    }

    @Transactional(readOnly = true)
    public List<ResultadoViews.JugadorPartidoView> jugadores(UUID partidoId, UUID teamId, String numero, String nombre) {
        Partido partido = partidoActivo(partidoId);
        Category categoria = categoria(partido);
        assertRead(categoria.getEdition().getLeague().getId());
        if (teamId == null || !equiposDelPartido(partido).contains(teamId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El equipo no juega este partido");
        }
        TeamEntry entrada = entradas.findByTeam_IdAndCategory_Id(teamId, partido.getIdCategoria()).orElse(null);
        if (entrada == null) {
            return new ArrayList<>();
        }
        String numeroFiltro = numero == null ? "" : numero.trim();
        String nombreFiltro = nombre == null ? "" : nombre.trim().toLowerCase(Locale.ROOT);
        List<ResultadoViews.JugadorPartidoView> filas = new ArrayList<>();
        for (Player jugador : jugadores.findByTeamEntry_IdOrderByCedulaAsc(entrada.getId())) {
            if (!"ACTIVO".equals(jugador.getEstado())) {
                continue;
            }
            String camisa = String.valueOf(jugador.getNumeroCamisa());
            if (!numeroFiltro.isEmpty() && !camisa.contains(numeroFiltro)) {
                continue;
            }
            String alias = jugador.getAlias() == null ? "" : jugador.getAlias();
            String busqueda = (jugador.getName() + " " + alias).toLowerCase(Locale.ROOT);
            if (!nombreFiltro.isEmpty() && !busqueda.contains(nombreFiltro)) {
                continue;
            }
            filas.add(new ResultadoViews.JugadorPartidoView(
                    jugador.getId(),
                    jugador.getNumeroCamisa(),
                    alias,
                    jugador.getPhoto() != null,
                    jugador.getRotationDegrees(),
                    false,
                    jugador.isHabilitado(),
                    null));
        }
        filas.sort(Comparator.comparingInt(ResultadoViews.JugadorPartidoView::getNumero).thenComparing(ResultadoViews.JugadorPartidoView::getAlias));
        Set<UUID> ids = new HashSet<>();
        for (ResultadoViews.JugadorPartidoView fila : filas) {
            ids.add(fila.getId());
        }
        Map<UUID, String> motivos = cierres.motivosSuspension(partido.getIdCategoria(), partido.getIdJornada(), ids);
        List<ResultadoViews.JugadorPartidoView> marcados = new ArrayList<>();
        for (ResultadoViews.JugadorPartidoView fila : filas) {
            String motivo = motivos.get(fila.getId());
            marcados.add(new ResultadoViews.JugadorPartidoView(
                    fila.getId(), fila.getNumero(), fila.getAlias(), fila.isHasFoto(), fila.getRotacion(), motivo != null, fila.isHabilitado(), motivo));
        }
        return marcados;
    }

    @Transactional
    public ResultadoViews.DetalleView guardarDetalle(UUID partidoId, ResultadoViews.DetalleGuardarRequest request) {
        Partido partido = partidoActivo(partidoId);
        Category categoria = categoria(partido);
        assertMarcador(categoria.getEdition().getLeague().getId(), partido);
        guardarArbitros(partido, categoria.getEdition().getLeague().getId(), request.getArbitros());
        guardarGoles(partido, request.getGoles());
        guardarTarjetas(partido, request.getTarjetas());
        guardarSanciones(partido, categoria.getEdition().getLeague().getId(), request.getSanciones());
        return detalle(partidoId);
    }

    private void guardarArbitros(Partido partido, UUID leagueId, List<ResultadoViews.ArbitroAsignadoRequest> pedidos) {
        Map<UUID, PartidoArbitro> existentes = new HashMap<>();
        for (PartidoArbitro asignado : partidosArbitros.findByIdPartido(partido.getId())) {
            existentes.put(asignado.getIdArbitro(), asignado);
        }
        Set<UUID> conservados = new HashSet<>();
        String usuario = usuario();
        if (pedidos != null) {
            for (ResultadoViews.ArbitroAsignadoRequest pedido : pedidos) {
                if (pedido.getArbitroId() == null || !conservados.add(pedido.getArbitroId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El árbitro está repetido");
                }
                Arbitro arbitro = arbitros.findById(pedido.getArbitroId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El árbitro no existe"));
                if (!leagueId.equals(arbitro.getIdLiga()) || !"ACTIVO".equals(arbitro.getEstado())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El árbitro debe estar activo en la liga");
                }
                PartidoArbitro asignado = existentes.get(arbitro.getId());
                boolean nuevo = asignado == null;
                if (nuevo) {
                    asignado = new PartidoArbitro();
                    asignado.setId(UUID.randomUUID());
                    asignado.setIdPartido(partido.getId());
                    asignado.setIdArbitro(arbitro.getId());
                    asignado.setFechaCreacion(OffsetDateTime.now());
                    asignado.setUsuarioCreacion(usuario);
                }
                asignado.setPito(pedido.isPito());
                asignado.setEstado("ACTIVO");
                asignado.setFechaModificacion(OffsetDateTime.now());
                asignado.setUsuarioModificacion(usuario);
                partidosArbitros.save(asignado);
            }
        }
        for (PartidoArbitro asignado : existentes.values()) {
            if (conservados.contains(asignado.getIdArbitro()) || "ELIMINADO".equals(asignado.getEstado())) {
                continue;
            }
            asignado.setEstado("ELIMINADO");
            asignado.setFechaModificacion(OffsetDateTime.now());
            asignado.setUsuarioModificacion(usuario);
            partidosArbitros.save(asignado);
        }
    }

    private void guardarGoles(Partido partido, List<ResultadoViews.GolJugadorRequest> pedidos) {
        Map<UUID, GolJugador> existentes = new HashMap<>();
        for (GolJugador gol : golesJugadores.findByIdPartido(partido.getId())) {
            existentes.put(gol.getIdJugador(), gol);
        }
        Set<UUID> equipos = equiposDelPartido(partido);
        Set<UUID> conservados = new HashSet<>();
        String usuario = usuario();
        if (pedidos != null) {
            for (ResultadoViews.GolJugadorRequest pedido : pedidos) {
                int cantidad = pedido.getCantidad() == null ? 0 : pedido.getCantidad();
                if (cantidad < 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad de goles debe ser cero o más");
                }
                if (cantidad == 0 || pedido.getJugadorId() == null) {
                    continue;
                }
                if (!conservados.add(pedido.getJugadorId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador está repetido");
                }
                Player jugador = jugadores.findById(pedido.getJugadorId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador no existe"));
                UUID equipo = jugador.getTeamEntry().getTeam().getId();
                if (!equipos.contains(equipo) || !partido.getIdCategoria().equals(jugador.getTeamEntry().getCategory().getId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador no pertenece a los equipos del partido");
                }
                GolJugador previo = existentes.get(jugador.getId());
                int actual = previo != null && "ACTIVO".equals(previo.getEstado()) ? previo.getCantidad() : 0;
                if (cantidad != actual) {
                    cierres.assertPuedeRegistrar(partido.getIdCategoria(), partido.getIdJornada(), jugador.getId());
                }
                GolJugador gol = existentes.get(jugador.getId());
                boolean nuevo = gol == null;
                if (nuevo) {
                    gol = new GolJugador();
                    gol.setId(UUID.randomUUID());
                    gol.setIdPartido(partido.getId());
                    gol.setIdJugador(jugador.getId());
                    gol.setFechaCreacion(OffsetDateTime.now());
                    gol.setUsuarioCreacion(usuario);
                }
                gol.setCantidad(cantidad);
                gol.setEstado("ACTIVO");
                gol.setFechaModificacion(OffsetDateTime.now());
                gol.setUsuarioModificacion(usuario);
                golesJugadores.save(gol);
            }
        }
        for (GolJugador gol : existentes.values()) {
            if (conservados.contains(gol.getIdJugador()) || "ELIMINADO".equals(gol.getEstado())) {
                continue;
            }
            cierres.assertPuedeRegistrar(partido.getIdCategoria(), partido.getIdJornada(), gol.getIdJugador());
            gol.setEstado("ELIMINADO");
            gol.setFechaModificacion(OffsetDateTime.now());
            gol.setUsuarioModificacion(usuario);
            golesJugadores.save(gol);
        }
    }

    private void guardarTarjetas(Partido partido, List<ResultadoViews.TarjetaJugadorRequest> pedidos) {
        Map<UUID, TarjetaJugador> existentes = new HashMap<>();
        for (TarjetaJugador tarjeta : tarjetasJugadores.findByIdPartido(partido.getId())) {
            existentes.put(tarjeta.getIdJugador(), tarjeta);
        }
        Set<UUID> equipos = equiposDelPartido(partido);
        LocalDate fecha = fechaDelPartido(partido);
        Set<UUID> conservados = new HashSet<>();
        String usuario = usuario();
        if (pedidos != null) {
            for (ResultadoViews.TarjetaJugadorRequest pedido : pedidos) {
                Integer amarillas = cantidadTarjeta(pedido.getAmarillas(), true);
                Integer rojas = cantidadTarjeta(pedido.getRojas(), false);
                String observacion = observacion(pedido.getObservacion());
                if (pedido.getJugadorId() == null || (amarillas == null && rojas == null && observacion == null)) {
                    continue;
                }
                if (!conservados.add(pedido.getJugadorId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador está repetido");
                }
                Player jugador = jugadores.findById(pedido.getJugadorId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador no existe"));
                UUID equipo = jugador.getTeamEntry().getTeam().getId();
                if (!equipos.contains(equipo) || !partido.getIdCategoria().equals(jugador.getTeamEntry().getCategory().getId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador no pertenece a los equipos del partido");
                }
                TarjetaJugador previa = existentes.get(jugador.getId());
                boolean activa = previa != null && "ACTIVO".equals(previa.getEstado());
                boolean igual = activa
                        && java.util.Objects.equals(previa.getAmarillas(), amarillas)
                        && java.util.Objects.equals(previa.getRojas(), rojas)
                        && java.util.Objects.equals(previa.getObservacion(), observacion);
                if (!igual) {
                    cierres.assertPuedeRegistrar(partido.getIdCategoria(), partido.getIdJornada(), jugador.getId());
                }
                TarjetaJugador tarjeta = existentes.get(jugador.getId());
                boolean nuevo = tarjeta == null;
                if (nuevo) {
                    tarjeta = new TarjetaJugador();
                    tarjeta.setId(UUID.randomUUID());
                    tarjeta.setIdPartido(partido.getId());
                    tarjeta.setIdJugador(jugador.getId());
                    tarjeta.setFechaCreacion(OffsetDateTime.now());
                    tarjeta.setUsuarioCreacion(usuario);
                }
                tarjeta.setIdJornada(partido.getIdJornada());
                tarjeta.setFecha(fecha);
                tarjeta.setAmarillas(amarillas);
                tarjeta.setRojas(rojas);
                tarjeta.setObservacion(observacion);
                tarjeta.setEstado("ACTIVO");
                tarjeta.setFechaModificacion(OffsetDateTime.now());
                tarjeta.setUsuarioModificacion(usuario);
                tarjetasJugadores.save(tarjeta);
            }
        }
        for (TarjetaJugador tarjeta : existentes.values()) {
            if (conservados.contains(tarjeta.getIdJugador()) || "ELIMINADO".equals(tarjeta.getEstado())) {
                continue;
            }
            cierres.assertPuedeRegistrar(partido.getIdCategoria(), partido.getIdJornada(), tarjeta.getIdJugador());
            tarjeta.setEstado("ELIMINADO");
            tarjeta.setFechaModificacion(OffsetDateTime.now());
            tarjeta.setUsuarioModificacion(usuario);
            tarjetasJugadores.save(tarjeta);
        }
    }

    private Integer cantidadTarjeta(Integer valor, boolean amarilla) {
        if (valor == null || valor == 0) {
            return null;
        }
        if (amarilla && (valor == 1 || valor == 2)) {
            return valor;
        }
        if (!amarilla && valor == 1) {
            return valor;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                amarilla ? "La tarjeta amarilla solo acepta 1 o 2" : "La tarjeta roja solo acepta 1");
    }

    private String observacion(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        String texto = valor.trim();
        if (texto.length() > 300) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La observación es demasiado larga");
        }
        return texto;
    }

    private void guardarSanciones(Partido partido, UUID leagueId, List<ResultadoViews.SancionPartidoRequest> pedidos) {
        Map<UUID, PartidoSancion> existentes = new HashMap<>();
        for (PartidoSancion sancion : partidosSanciones.findByIdPartido(partido.getId())) {
            existentes.put(sancion.getIdJugador(), sancion);
        }
        Set<UUID> equipos = equiposDelPartido(partido);
        LocalDate fecha = fechaDelPartido(partido);
        Set<UUID> conservados = new HashSet<>();
        String usuario = usuario();
        if (pedidos != null) {
            for (ResultadoViews.SancionPartidoRequest pedido : pedidos) {
                String observacion = observacion(pedido.getObservacion());
                List<UUID> pedidas = pedido.getSancionIds() == null ? new ArrayList<>() : pedido.getSancionIds();
                if (pedido.getJugadorId() == null || (pedidas.isEmpty() && observacion == null)) {
                    continue;
                }
                if (!conservados.add(pedido.getJugadorId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador está repetido");
                }
                Player jugador = jugadores.findById(pedido.getJugadorId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador no existe"));
                UUID equipo = jugador.getTeamEntry().getTeam().getId();
                if (!equipos.contains(equipo) || !partido.getIdCategoria().equals(jugador.getTeamEntry().getCategory().getId())) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El jugador no pertenece a los equipos del partido");
                }
                Set<UUID> unicas = new HashSet<>();
                for (UUID sancionId : pedidas) {
                    if (sancionId == null || !unicas.add(sancionId)) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sanción está repetida");
                    }
                    SancionJugador catalogo = sancionesJugador.findById(sancionId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sanción no existe"));
                    if (!leagueId.equals(catalogo.getIdLiga()) || !"ACTIVO".equals(catalogo.getEstado())) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La sanción debe estar activa en la liga");
                    }
                }
                PartidoSancion sancion = existentes.get(jugador.getId());
                if (sancionCambio(sancion, unicas, observacion)) {
                    cierres.assertPuedeRegistrar(partido.getIdCategoria(), partido.getIdJornada(), jugador.getId());
                }
                boolean nuevo = sancion == null;
                if (nuevo) {
                    sancion = new PartidoSancion();
                    sancion.setId(UUID.randomUUID());
                    sancion.setIdPartido(partido.getId());
                    sancion.setIdJugador(jugador.getId());
                    sancion.setFechaCreacion(OffsetDateTime.now());
                    sancion.setUsuarioCreacion(usuario);
                }
                sancion.setIdJornada(partido.getIdJornada());
                sancion.setFecha(fecha);
                sancion.setObservacion(observacion);
                sancion.setEstado("ACTIVO");
                sancion.setFechaModificacion(OffsetDateTime.now());
                sancion.setUsuarioModificacion(usuario);
                partidosSanciones.save(sancion);
                sincronizarDetalle(sancion, unicas, usuario);
            }
        }
        for (PartidoSancion sancion : existentes.values()) {
            if (conservados.contains(sancion.getIdJugador()) || "ELIMINADO".equals(sancion.getEstado())) {
                continue;
            }
            cierres.assertPuedeRegistrar(partido.getIdCategoria(), partido.getIdJornada(), sancion.getIdJugador());
            sancion.setEstado("ELIMINADO");
            sancion.setFechaModificacion(OffsetDateTime.now());
            sancion.setUsuarioModificacion(usuario);
            partidosSanciones.save(sancion);
            sincronizarDetalle(sancion, new HashSet<>(), usuario);
        }
    }

    private boolean sancionCambio(PartidoSancion sancion, Set<UUID> pedidas, String observacion) {
        if (sancion == null || !"ACTIVO".equals(sancion.getEstado())) {
            return true;
        }
        if (!java.util.Objects.equals(sancion.getObservacion(), observacion)) {
            return true;
        }
        Set<UUID> actuales = new HashSet<>();
        for (PartidoSancionDetalle detalle : partidosSancionesDetalle.findByIdPartidoSancion(sancion.getId())) {
            if ("ACTIVO".equals(detalle.getEstado())) {
                actuales.add(detalle.getIdSancionJugador());
            }
        }
        return !actuales.equals(pedidas);
    }

    private void sincronizarDetalle(PartidoSancion sancion, Set<UUID> pedidas, String usuario) {
        Map<UUID, PartidoSancionDetalle> existentes = new HashMap<>();
        for (PartidoSancionDetalle detalle : partidosSancionesDetalle.findByIdPartidoSancion(sancion.getId())) {
            existentes.put(detalle.getIdSancionJugador(), detalle);
        }
        for (UUID sancionId : pedidas) {
            PartidoSancionDetalle detalle = existentes.get(sancionId);
            boolean nuevo = detalle == null;
            if (nuevo) {
                detalle = new PartidoSancionDetalle();
                detalle.setId(UUID.randomUUID());
                detalle.setIdPartidoSancion(sancion.getId());
                detalle.setIdSancionJugador(sancionId);
                detalle.setFechaCreacion(OffsetDateTime.now());
                detalle.setUsuarioCreacion(usuario);
            }
            detalle.setEstado("ACTIVO");
            detalle.setFechaModificacion(OffsetDateTime.now());
            detalle.setUsuarioModificacion(usuario);
            partidosSancionesDetalle.save(detalle);
        }
        for (PartidoSancionDetalle detalle : existentes.values()) {
            if (pedidas.contains(detalle.getIdSancionJugador()) || "ELIMINADO".equals(detalle.getEstado())) {
                continue;
            }
            detalle.setEstado("ELIMINADO");
            detalle.setFechaModificacion(OffsetDateTime.now());
            detalle.setUsuarioModificacion(usuario);
            partidosSancionesDetalle.save(detalle);
        }
    }

    private LocalDate fechaDelPartido(Partido partido) {
        if (partido.getFecha() != null) {
            return partido.getFecha();
        }
        return jornadas.findById(partido.getIdJornada()).map(Jornada::getFecha).orElse(null);
    }

    private Partido partidoActivo(UUID id) {
        Partido partido = partidos.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El partido no existe"));
        if (!"ACTIVO".equals(partido.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El partido no está activo");
        }
        return partido;
    }

    private Category categoria(Partido partido) {
        return categories.findById(partido.getIdCategoria())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe"));
    }

    private String nombreEquipo(UUID id) {
        if (id == null) {
            return "Por definir";
        }
        return teams.findById(id).map(Team::getName).orElse("Por definir");
    }

    private ResultadoViews.EquipoOpcionView opcionEquipo(UUID id) {
        if (id == null) {
            return null;
        }
        return new ResultadoViews.EquipoOpcionView(id, nombreEquipo(id));
    }

    private boolean puedeEditar(UUID leagueId, Partido partido) {
        AppUser user = actual();
        if (user.isMaster()) {
            return true;
        }
        boolean admin = user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId)
                        && "ADMINISTRATIVO".equals(membership.getRole()));
        if (admin) {
            return true;
        }
        boolean asistente = user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId)
                        && "ASISTENTE".equals(membership.getRole()));
        Jornada jornada = jornadas.findById(partido.getIdJornada()).orElse(null);
        LocalDate dia = partido.getFecha() != null ? partido.getFecha() : jornada == null ? null : jornada.getFecha();
        return asistente && LocalDate.now().equals(dia);
    }

    private void assertMarcador(UUID leagueId, Partido partido) {
        if (cierres.jornadaCerrada(partido.getIdJornada())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La jornada está cerrada");
        }
        if (!puedeEditar(leagueId, partido)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para modificar este marcador");
        }
    }

    private Contexto contexto(Edition edition, UUID categoryId) {
        Contexto contexto = new Contexto();
        List<UUID> categorias = new ArrayList<>();
        for (Category categoria : categories.findByEdition_IdAndEstadoOrderByNameAsc(edition.getId(), "ACTIVO")) {
            contexto.porCategoria.put(categoria.getId(), categoria);
            contexto.categoriasEdicion.add(categoria.getId());
            categorias.add(categoria.getId());
        }
        if (categoryId != null && !contexto.categoriasEdicion.contains(categoryId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría no pertenece a esta edición");
        }
        if (!categorias.isEmpty()) {
            for (Jornada jornada : jornadas.findByIdCategoriaInAndEstado(categorias, "ACTIVO")) {
                contexto.porJornada.put(jornada.getId(), jornada);
            }
            for (Partido partido : partidos.findByIdCategoriaInAndEstado(categorias, "ACTIVO")) {
                if (categoryId != null && !categoryId.equals(partido.getIdCategoria())) {
                    continue;
                }
                Jornada jornada = contexto.porJornada.get(partido.getIdJornada());
                if (jornada == null || !"ACTIVO".equals(jornada.getEstado())) {
                    continue;
                }
                contexto.partidos.add(partido);
            }
        }
        for (Cancha cancha : canchas.buscar(edition.getLeague().getId(), "", "")) {
            contexto.porCancha.put(cancha.getId(), nombreCancha(cancha));
            contexto.descripcionCancha.put(cancha.getId(),
                    cancha.getDescripcion() == null ? "" : cancha.getDescripcion());
        }
        return contexto;
    }

    private static String nombreCancha(Cancha cancha) {
        if (cancha == null) {
            return null;
        }
        String alias = cancha.getAlias();
        if (alias != null && !alias.trim().isEmpty()) {
            return alias.trim();
        }
        return cancha.getDescripcion();
    }

    private Edition edition(UUID id) {
        return editions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La edición no existe"));
    }

    private String usuario() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
    }

    private AppUser actual() {
        return users.findWithMembershipsByUsername(usuario())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private void assertRead(UUID leagueId) {
        AppUser user = actual();
        boolean miembro = user.isMaster() || user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId));
        if (!miembro) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta liga");
        }
    }

    private static final class Contexto {
        private final Map<UUID, Category> porCategoria = new HashMap<>();
        private final Set<UUID> categoriasEdicion = new HashSet<>();
        private final Map<UUID, Jornada> porJornada = new HashMap<>();
        private final Map<UUID, String> porCancha = new HashMap<>();
        private final Map<UUID, String> descripcionCancha = new HashMap<>();
        private final Map<UUID, Team> porEquipo = new HashMap<>();
        private final List<Partido> partidos = new ArrayList<>();
        private final Map<UUID, BigDecimal> cobrado = new HashMap<>();
        private final Map<UUID, Set<UUID>> equiposCobrados = new HashMap<>();
        private final Set<UUID> conGoles = new HashSet<>();
        private final Set<UUID> conArbitro = new HashSet<>();
        private final Set<UUID> arbitroNoPito = new HashSet<>();
        private boolean golesListos;
        private boolean arbitrosListos;
        private final Map<UUID, Map<UUID, String[]>> nombresClasificacion = new HashMap<>();
    }
}
