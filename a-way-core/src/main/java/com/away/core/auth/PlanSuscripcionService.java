package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PlanSuscripcionService {

    private static final Set<String> PERIODOS = new HashSet<String>(
            Arrays.asList("MENSUAL", "TRIMESTRAL", "SEMESTRAL", "ANUAL"));

    private final PlanSuscripcionRepository planes;
    private final AppUserRepository users;

    public PlanSuscripcionService(PlanSuscripcionRepository planes, AppUserRepository users) {
        this.planes = planes;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<PlanSuscripcionViews.PlanView> listar(String nombre, String estado) {
        exigirMaster();
        String texto = nombre == null || nombre.trim().isEmpty()
                ? ""
                : "%" + nombre.trim().toLowerCase(Locale.ROOT) + "%";
        String filtroEstado = estado == null ? "" : estado.trim();
        return planes.buscar(texto, filtroEstado).stream()
                .sorted(Comparator.comparing(PlanSuscripcion::getOrden, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(PlanSuscripcion::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(this::vista)
                .collect(Collectors.toList());
    }

    @Transactional
    public PlanSuscripcionViews.PlanView crear(PlanSuscripcionViews.PlanRequest request) {
        String actor = exigirMaster();
        String nombre = nombre(request.getNombre());
        asegurarUnico(nombre, null);
        PlanSuscripcion plan = new PlanSuscripcion();
        plan.setId(UUID.randomUUID());
        plan.setNombre(nombre);
        plan.setPeriodoVigencia(periodo(request.getPeriodoVigencia()));
        plan.setPrecio(precio(request.getPrecio()));
        plan.setOrden(orden(request.getOrden()));
        plan.setEstado(estado(request.getEstado()));
        auditar(plan, actor, true);
        return vista(planes.save(plan));
    }

    @Transactional
    public PlanSuscripcionViews.PlanView actualizar(UUID id, PlanSuscripcionViews.PlanRequest request) {
        String actor = exigirMaster();
        PlanSuscripcion plan = plan(id);
        if ("ELIMINADO".equals(plan.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El plan ya no está disponible");
        }
        String nombre = nombre(request.getNombre());
        asegurarUnico(nombre, plan.getId());
        plan.setNombre(nombre);
        plan.setPeriodoVigencia(periodo(request.getPeriodoVigencia()));
        plan.setPrecio(precio(request.getPrecio()));
        plan.setOrden(orden(request.getOrden()));
        plan.setEstado(estado(request.getEstado()));
        auditar(plan, actor, false);
        return vista(planes.save(plan));
    }

    @Transactional
    public void inactivar(UUID id) {
        String actor = exigirMaster();
        PlanSuscripcion plan = plan(id);
        if (!"ACTIVO".equals(plan.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El plan ya no está activo");
        }
        plan.setEstado("INACTIVO");
        auditar(plan, actor, false);
        planes.save(plan);
    }

    private void asegurarUnico(String nombre, UUID excepto) {
        long coincidencias = excepto == null
                ? planes.contarNombre(nombre)
                : planes.contarNombreExcepto(nombre, excepto);
        if (coincidencias > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ya existe un plan con ese nombre");
        }
    }

    private String nombre(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre es obligatorio");
        }
        if (texto.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre no puede superar 80 caracteres");
        }
        return texto;
    }

    private String periodo(String valor) {
        String texto = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!PERIODOS.contains(texto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El periodo de vigencia debe ser mensual, trimestral, semestral o anual");
        }
        return texto;
    }

    private BigDecimal precio(BigDecimal valor) {
        if (valor == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio es obligatorio");
        }
        if (valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El precio no puede ser negativo");
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private int orden(Integer valor) {
        if (valor == null || valor < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El orden debe ser un entero positivo");
        }
        return valor;
    }

    private String estado(String valor) {
        if ("ACTIVO".equals(valor) || "INACTIVO".equals(valor)) {
            return valor;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado debe ser activo o inactivo");
    }

    private PlanSuscripcionViews.PlanView vista(PlanSuscripcion plan) {
        return new PlanSuscripcionViews.PlanView(plan.getId(), plan.getNombre(), plan.getPeriodoVigencia(),
                plan.getPrecio(), plan.getOrden(), plan.getEstado());
    }

    private PlanSuscripcion plan(UUID id) {
        return planes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El plan no existe"));
    }

    private void auditar(PlanSuscripcion plan, String usuario, boolean nuevo) {
        OffsetDateTime ahora = OffsetDateTime.now();
        if (nuevo) {
            plan.setFechaCreacion(ahora);
            plan.setUsuarioCreacion(usuario);
        }
        plan.setFechaModificacion(ahora);
        plan.setUsuarioModificacion(usuario);
    }

    private String exigirMaster() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        AppUser actor = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!actor.isMaster()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el master administra los planes");
        }
        return actor.getUsername();
    }
}
