package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/planes-suscripcion")
public class PlanSuscripcionController {

    private final PlanSuscripcionService planes;

    public PlanSuscripcionController(PlanSuscripcionService planes) {
        this.planes = planes;
    }

    @GetMapping
    public List<PlanSuscripcionViews.PlanView> listar(@RequestParam(required = false) String nombre,
                                                      @RequestParam(required = false) String estado) {
        return planes.listar(nombre, estado);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanSuscripcionViews.PlanView crear(@Valid @RequestBody PlanSuscripcionViews.PlanRequest request) {
        return planes.crear(request);
    }

    @PutMapping("/{id}")
    public PlanSuscripcionViews.PlanView actualizar(@PathVariable UUID id,
                                                    @Valid @RequestBody PlanSuscripcionViews.PlanRequest request) {
        return planes.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inactivar(@PathVariable UUID id) {
        planes.inactivar(id);
    }
}
