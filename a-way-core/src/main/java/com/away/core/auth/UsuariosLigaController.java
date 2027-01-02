package com.away.core.auth;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios-liga")
public class UsuariosLigaController {

    private final InvitacionUsuarioService invitaciones;

    public UsuariosLigaController(InvitacionUsuarioService invitaciones) {
        this.invitaciones = invitaciones;
    }

    @GetMapping
    public InvitacionViews.ListaView listar(HttpServletRequest request) {
        return invitaciones.listar(ligaHeader(request), null);
    }

    @PostMapping
    public InvitacionViews.AltaView alta(@RequestBody InvitacionViews.AltaRequest request, HttpServletRequest httpRequest) {
        InvitacionViews.AltaRequest body = request == null ? new InvitacionViews.AltaRequest() : request;
        return invitaciones.alta(body.getCorreo(), ligaHeader(httpRequest), body.getLeagueId());
    }

    @PostMapping("/{id}/reenviar")
    public InvitacionViews.AltaView reenviar(@PathVariable UUID id, HttpServletRequest request) {
        return invitaciones.reenviar(id, ligaHeader(request), null);
    }

    @PostMapping("/{id}/eliminar")
    public InvitacionViews.AltaView eliminar(@PathVariable UUID id, HttpServletRequest request) {
        return invitaciones.eliminar(id, ligaHeader(request), null);
    }

    private UUID ligaHeader(HttpServletRequest request) {
        String valor = request.getHeader("X-Liga-Id");
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(valor.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
