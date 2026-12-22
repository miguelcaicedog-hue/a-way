package com.away.core.auth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/menu-roles")
public class MenuRolController {

    private final MenuRolService menus;

    public MenuRolController(MenuRolService menus) {
        this.menus = menus;
    }

    @GetMapping
    public List<MenuRolService.NodoView> listar(@RequestParam UUID leagueId, @RequestParam String rol) {
        return menus.listar(leagueId, rol);
    }

    @GetMapping("/opciones")
    public List<String> opciones(@RequestParam UUID leagueId, Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return menus.opcionesDe(principal.getName(), leagueId);
    }

    @PutMapping
    public List<MenuRolService.NodoView> guardar(@RequestBody GuardarRequest request) {
        return menus.guardar(request.getLeagueId(), request.getRol(), request.getHabilitados());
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
