package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/funcionalidades-segundo-factor")
public class FuncionalidadSegundoFactorController {

    private final FuncionalidadSegundoFactorService asignaciones;

    public FuncionalidadSegundoFactorController(FuncionalidadSegundoFactorService asignaciones) {
        this.asignaciones = asignaciones;
    }

    @GetMapping
    public List<FuncionalidadSegundoFactorService.ItemView> listar(@RequestParam(required = false) UUID leagueId,
                                                                  @RequestParam String rol) {
        return asignaciones.listar(leagueId, rol);
    }

    @GetMapping("/mias")
    public List<String> mias(@RequestParam(required = false) UUID leagueId, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return asignaciones.deUsuario(principal.getName(), leagueId);
    }

    @PutMapping
    public List<FuncionalidadSegundoFactorService.ItemView> guardar(@RequestBody GuardarRequest request) {
        return asignaciones.guardar(request.getLeagueId(), request.getRol(), request.getExigidos(), request.getClave());
    }

    public static class GuardarRequest {
        private UUID leagueId;
        private String rol;
        private List<String> exigidos;
        private String clave;

        public UUID getLeagueId() {
            return leagueId;
        }

        public void setLeagueId(UUID leagueId) {
            this.leagueId = leagueId;
        }

        public String getRol() {
            return rol;
        }

        public void setRol(String rol) {
            this.rol = rol;
        }

        public List<String> getExigidos() {
            return exigidos;
        }

        public void setExigidos(List<String> exigidos) {
            this.exigidos = exigidos;
        }

        public String getClave() {
            return clave;
        }

        public void setClave(String clave) {
            this.clave = clave;
        }
    }
}
