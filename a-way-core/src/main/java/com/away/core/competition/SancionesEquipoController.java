package com.away.core.competition;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/sanciones-equipo")
public class SancionesEquipoController {

    private final SancionesEquipoService sanciones;

    public SancionesEquipoController(SancionesEquipoService sanciones) {
        this.sanciones = sanciones;
    }

    @GetMapping
    public SancionesEquipoViews.PanelView listar(@RequestParam UUID editionId,
                                                 @RequestParam UUID categoryId,
                                                 @RequestParam(required = false) UUID groupId,
                                                 @RequestParam(required = false) String nombre) {
        return sanciones.listar(editionId, categoryId, groupId, nombre);
    }

    @GetMapping("/equipo")
    public SancionesEquipoViews.DetalleView detalle(@RequestParam UUID categoryId, @RequestParam UUID teamId) {
        return sanciones.detalle(categoryId, teamId);
    }

    @PostMapping
    public SancionesEquipoViews.DetalleView agregar(@RequestBody SancionesEquipoViews.AgregarRequest request) {
        return sanciones.agregar(request);
    }

    @DeleteMapping("/{id}")
    public void quitar(@PathVariable UUID id) {
        sanciones.quitar(id);
    }
}
