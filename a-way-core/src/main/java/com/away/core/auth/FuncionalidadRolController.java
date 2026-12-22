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
@RequestMapping("/api/funcionalidades-roles")
public class FuncionalidadRolController {

    private final FuncionalidadRolService funcionalidades;

    public FuncionalidadRolController(FuncionalidadRolService funcionalidades) {
        this.funcionalidades = funcionalidades;
    }

    @GetMapping
    public List<FuncionalidadRolService.ItemView> listar(@RequestParam UUID leagueId, @RequestParam String rol) {
        return funcionalidades.listar(leagueId, rol);
    }

    @GetMapping("/mias")
    public List<String> mias(@RequestParam UUID leagueId, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return funcionalidades.deUsuario(principal.getName(), leagueId);
    }

    @PutMapping
    public List<FuncionalidadRolService.ItemView> guardar(@RequestBody GuardarRequest request) {
        return funcionalidades.guardar(request.getLeagueId(), request.getRol(), request.getHabilitados());
    }

    public static class GuardarRequest {
        private UUID leagueId;
        private String rol;
        private List<String> habilitados;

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

        public List<String> getHabilitados() {
            return habilitados;
        }

        public void setHabilitados(List<String> habilitados) {
            this.habilitados = habilitados;
        }
    }
}
