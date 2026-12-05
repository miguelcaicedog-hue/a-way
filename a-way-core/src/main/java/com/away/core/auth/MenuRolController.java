package com.away.core.auth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/menu-roles")
public class MenuRolController {

    private final MenuRolService menus;

    public MenuRolController(MenuRolService menus) {
        this.menus = menus;
    }

    @GetMapping
    public List<MenuRolService.NodoView> listar(@RequestParam String rol) {
        return menus.listar(rol);
    }

    @PutMapping
    public List<MenuRolService.NodoView> guardar(@RequestBody GuardarRequest request) {
        return menus.guardar(request.getRol(), request.getHabilitados());
    }

    public static class GuardarRequest {
        private String rol;
        private List<String> habilitados;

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
