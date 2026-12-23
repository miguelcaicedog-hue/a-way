package com.away.core.competition;

import com.away.core.auth.AppUser;
import com.away.core.auth.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SancionesEquipoService {

    private final CategoryRepository categories;
    private final TeamEntryRepository entradas;
    private final GrupoRepository grupos;
    private final GrupoEquipoRepository asignaciones;
    private final SancionEquipoRepository sanciones;
    private final AppUserRepository users;

    public SancionesEquipoService(CategoryRepository categories, TeamEntryRepository entradas, GrupoRepository grupos,
                                  GrupoEquipoRepository asignaciones, SancionEquipoRepository sanciones,
                                  AppUserRepository users) {
        this.categories = categories;
        this.entradas = entradas;
        this.grupos = grupos;
        this.asignaciones = asignaciones;
        this.sanciones = sanciones;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public SancionesEquipoViews.PanelView listar(UUID editionId, UUID categoryId, UUID groupId, String nombre) {
        Category categoria = categoria(editionId, categoryId);
        assertRead(categoria.getEdition().getLeague().getId());
        List<Grupo> activos = grupos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO");
        Map<UUID, Grupo> grupoPorId = new HashMap<>();
        List<SancionesEquipoViews.GrupoView> vistaGrupos = new ArrayList<>();
        for (Grupo grupo : activos) {
            grupoPorId.put(grupo.getId(), grupo);
            vistaGrupos.add(new SancionesEquipoViews.GrupoView(grupo.getId(), grupo.getNombre()));
        }
        Map<UUID, Grupo> grupoDeEquipo = new HashMap<>();
        for (GrupoEquipo puesto : asignaciones.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO")) {
            Grupo grupo = grupoPorId.get(puesto.getIdGrupo());
            if (grupo != null && puesto.getEquipo() != null) {
                grupoDeEquipo.put(puesto.getEquipo().getId(), grupo);
            }
        }
        Map<UUID, int[]> totales = totales(categoryId);
        String texto = nombre == null ? "" : nombre.trim().toLowerCase();
        List<SancionesEquipoViews.EquipoView> filas = new ArrayList<>();
        for (TeamEntry entrada : entradas.findByCategory_IdOrderByTeam_NameAsc(categoryId)) {
            Team equipo = entrada.getTeam();
            if (equipo == null || "ELIMINADO".equals(equipo.getEstado())) {
                continue;
            }
            Grupo grupo = grupoDeEquipo.get(equipo.getId());
            if (groupId != null && (grupo == null || !groupId.equals(grupo.getId()))) {
                continue;
            }
            if (!texto.isEmpty() && !equipo.getName().toLowerCase().contains(texto)) {
                continue;
            }
            int[] total = totales.getOrDefault(equipo.getId(), new int[] {0, 0});
            filas.add(new SancionesEquipoViews.EquipoView(
                    equipo.getId(),
                    equipo.getName(),
                    grupo == null ? null : grupo.getId(),
                    grupo == null ? "Sin grupo" : grupo.getNombre(),
                    total[0],
                    total[1]));
        }
        return new SancionesEquipoViews.PanelView(vistaGrupos, filas);
    }

    @Transactional(readOnly = true)
    public SancionesEquipoViews.DetalleView detalle(UUID categoryId, UUID teamId) {
        Category categoria = categoriaDe(categoryId);
        assertRead(categoria.getEdition().getLeague().getId());
        Team equipo = equipoInscrito(categoryId, teamId);
        return detalleDe(categoria, equipo);
    }

    @Transactional
    public SancionesEquipoViews.DetalleView agregar(SancionesEquipoViews.AgregarRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica la sanción");
        }
        Category categoria = categoriaDe(request.getCategoryId());
        assertStaff(categoria.getEdition().getLeague().getId());
        Team equipo = equipoInscrito(categoria.getId(), request.getTeamId());
        String tipo = tipo(request.getTipo());
        int puntos = cantidad(request.getPuntos(), "PUNTOS".equals(tipo) || "AMBOS".equals(tipo), "los puntos");
        int goles = cantidad(request.getGoles(), "GOLES".equals(tipo) || "AMBOS".equals(tipo), "los goles");
        String motivo = motivo(request.getMotivo());
        String usuario = usuario();
        OffsetDateTime ahora = OffsetDateTime.now();
        SancionEquipo sancion = new SancionEquipo();
        sancion.setId(UUID.randomUUID());
        sancion.setIdLiga(categoria.getEdition().getLeague().getId());
        sancion.setIdCategoria(categoria.getId());
        sancion.setIdEquipo(equipo.getId());
        sancion.setTipo(tipo);
        sancion.setPuntos(puntos);
        sancion.setGoles(goles);
        sancion.setMotivo(motivo);
        sancion.setFechaSancion(LocalDate.now(ZoneId.of("America/Guayaquil")));
        sancion.setFechaCreacion(ahora);
        sancion.setFechaModificacion(ahora);
        sancion.setUsuarioCreacion(usuario);
        sancion.setUsuarioModificacion(usuario);
        sancion.setEstado("ACTIVO");
        sanciones.save(sancion);
        return detalleDe(categoria, equipo);
    }

    @Transactional
    public void quitar(UUID sancionId) {
        SancionEquipo sancion = sanciones.findById(sancionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La sanción no existe"));
        Category categoria = categories.findById(sancion.getIdCategoria())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe"));
        assertStaff(categoria.getEdition().getLeague().getId());
        if (!"ACTIVO".equals(sancion.getEstado())) {
            return;
        }
        sancion.setEstado("ELIMINADO");
        sancion.setFechaModificacion(OffsetDateTime.now());
        sancion.setUsuarioModificacion(usuario());
        sanciones.save(sancion);
    }

    private SancionesEquipoViews.DetalleView detalleDe(Category categoria, Team equipo) {
        String grupo = "Sin grupo";
        Map<UUID, String> nombres = new HashMap<>();
        for (Grupo item : grupos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoria.getId(), "ACTIVO")) {
            nombres.put(item.getId(), item.getNombre());
        }
        for (GrupoEquipo puesto : asignaciones.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoria.getId(), "ACTIVO")) {
            if (puesto.getEquipo() != null && equipo.getId().equals(puesto.getEquipo().getId())) {
                String nombre = nombres.get(puesto.getIdGrupo());
                if (nombre != null) {
                    grupo = nombre;
                }
                break;
            }
        }
        List<SancionesEquipoViews.SancionView> vista = new ArrayList<>();
        for (SancionEquipo sancion : sanciones.findByIdCategoriaAndIdEquipoAndEstadoOrderByFechaSancionDescFechaCreacionDesc(
                categoria.getId(), equipo.getId(), "ACTIVO")) {
            vista.add(new SancionesEquipoViews.SancionView(
                    sancion.getId(),
                    sancion.getTipo(),
                    etiqueta(sancion.getTipo()),
                    sancion.getPuntos(),
                    sancion.getGoles(),
                    sancion.getMotivo(),
                    sancion.getFechaSancion()));
        }
        return new SancionesEquipoViews.DetalleView(equipo.getId(), equipo.getName(), grupo, vista);
    }

    private Map<UUID, int[]> totales(UUID categoryId) {
        Map<UUID, int[]> totales = new HashMap<>();
        for (SancionEquipo sancion : sanciones.findByIdCategoriaAndEstado(categoryId, "ACTIVO")) {
            int[] total = totales.computeIfAbsent(sancion.getIdEquipo(), key -> new int[] {0, 0});
            total[0] += sancion.getPuntos();
            total[1] += sancion.getGoles();
        }
        return totales;
    }

    private Category categoria(UUID editionId, UUID categoryId) {
        Category categoria = categoriaDe(categoryId);
        if (editionId == null || !editionId.equals(categoria.getEdition().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría no pertenece a esta edición");
        }
        return categoria;
    }

    private Category categoriaDe(UUID categoryId) {
        if (categoryId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige una categoría");
        }
        return categories.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe"));
    }

    private Team equipoInscrito(UUID categoryId, UUID teamId) {
        if (teamId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige un equipo");
        }
        TeamEntry entrada = entradas.findByTeam_IdAndCategory_Id(teamId, categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El equipo no está inscrito en esta categoría"));
        Team equipo = entrada.getTeam();
        if (equipo == null || "ELIMINADO".equals(equipo.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El equipo no está inscrito en esta categoría");
        }
        return equipo;
    }

    private String tipo(String tipo) {
        if ("PUNTOS".equals(tipo) || "GOLES".equals(tipo) || "AMBOS".equals(tipo)) {
            return tipo;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige el tipo de sanción");
    }

    private int cantidad(Integer valor, boolean requerida, String nombre) {
        if (!requerida) {
            return 0;
        }
        if (valor == null || valor < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica " + nombre + " a reducir");
        }
        return valor;
    }

    private String motivo(String motivo) {
        String texto = motivo == null ? "" : motivo.trim();
        if (texto.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el motivo");
        }
        if (texto.length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El motivo no puede superar 200 caracteres");
        }
        return texto;
    }

    private String etiqueta(String tipo) {
        if ("GOLES".equals(tipo)) {
            return "Reducción de goles";
        }
        if ("AMBOS".equals(tipo)) {
            return "Reducción de puntos y goles";
        }
        return "Reducción de puntos";
    }

    private void assertRead(UUID leagueId) {
        AppUser user = users.findWithMembershipsByUsername(usuario())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        boolean miembro = user.isMaster() || user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId));
        if (!miembro) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta liga");
        }
    }

    private void assertStaff(UUID leagueId) {
        AppUser user = users.findWithMembershipsByUsername(usuario())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (user.isMaster()) {
            return;
        }
        boolean admin = user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId)
                        && ("ADMINISTRATIVO".equals(membership.getRole())
                                || "ASISTENTE".equals(membership.getRole())));
        if (!admin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para modificar esta liga");
        }
    }

    private String usuario() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
