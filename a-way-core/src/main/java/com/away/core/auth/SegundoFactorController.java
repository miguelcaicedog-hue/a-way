package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;

@RestController
@RequestMapping("/api/auth")
public class SegundoFactorController {

    private final SegundoFactorService segundoFactor;

    public SegundoFactorController(SegundoFactorService segundoFactor) {
        this.segundoFactor = segundoFactor;
    }

    @GetMapping("/segundo-factor")
    public SegundoFactorViews.EstadoView estado(Principal principal) {
        return segundoFactor.estado(exigir(principal));
    }

    @PostMapping("/segundo-factor/iniciar")
    public SegundoFactorViews.InicioView iniciar(Principal principal) {
        return segundoFactor.iniciar(exigir(principal));
    }

    @PostMapping("/segundo-factor/confirmar")
    public SegundoFactorViews.CodigosView confirmar(Principal principal,
                                                    @RequestBody SegundoFactorViews.CodigoRequest request) {
        String codigo = request == null ? null : request.getCodigo();
        return segundoFactor.confirmar(exigir(principal), codigo);
    }

    @PostMapping("/segundo-factor/desactivar")
    public void desactivar(Principal principal, @RequestBody SegundoFactorViews.ClaveCodigoRequest request) {
        String clave = request == null ? null : request.getClave();
        String codigo = request == null ? null : request.getCodigo();
        segundoFactor.desactivar(exigir(principal), clave, codigo);
    }

    @PostMapping("/segundo-factor/codigos-respaldo")
    public SegundoFactorViews.CodigosView regenerar(Principal principal,
                                                    @RequestBody SegundoFactorViews.ClaveCodigoRequest request) {
        String clave = request == null ? null : request.getClave();
        String codigo = request == null ? null : request.getCodigo();
        return segundoFactor.regenerarCodigos(exigir(principal), clave, codigo);
    }

    private String exigir(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return principal.getName();
    }
}
