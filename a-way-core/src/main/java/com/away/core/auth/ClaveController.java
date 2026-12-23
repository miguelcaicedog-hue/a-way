package com.away.core.auth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/auth")
public class ClaveController {

    private final ClaveService claves;

    public ClaveController(ClaveService claves) {
        this.claves = claves;
    }

    @GetMapping("/politica-clave")
    public ClaveViews.PoliticaView politica() {
        return claves.politica();
    }

    @PostMapping("/cambiar-clave")
    public void cambiar(@RequestBody ClaveViews.CambioRequest request, HttpServletRequest httpRequest) {
        claves.cambiar(request);
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.removeAttribute(OlvideClaveService.SESION_CLAVE_TEMPORAL);
        }
    }
}
