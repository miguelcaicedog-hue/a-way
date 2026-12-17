package com.away.core.tiktok;

import com.away.core.auth.AppUser;
import com.away.core.auth.AppUserRepository;
import com.away.core.auth.League;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.UUID;

@Component
class TikTokAccess {

    private final AppUserRepository users;
    private final TikTokLeagueRepository leagues;

    TikTokAccess(AppUserRepository users, TikTokLeagueRepository leagues) {
        this.users = users;
        this.leagues = leagues;
    }

    League league(UUID id) {
        return leagues.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
    }

    String usuario() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getName();
    }

    AppUser actual() {
        return users.findWithMembershipsByUsername(usuario())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    void assertRead(UUID leagueId) {
        AppUser user = actual();
        boolean miembro = user.isMaster() || user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId));
        if (!miembro) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta liga");
        }
    }

    void assertWrite(UUID leagueId) {
        AppUser user = actual();
        if (user.isMaster()) {
            return;
        }
        boolean admin = user.getMemberships().stream()
                .anyMatch(membership -> membership.getLeague().getId().equals(leagueId)
                        && "ADMINISTRATIVO".equals(membership.getRole()));
        if (!admin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para modificar esta liga");
        }
    }

    void auditarNuevo(TikTokVideoCola fila, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        fila.setFechaCreacion(ahora);
        fila.setUsuarioCreacion(usuario);
        fila.setFechaModificacion(ahora);
        fila.setUsuarioModificacion(usuario);
    }

    void auditar(TikTokVideoCola fila, String usuario) {
        fila.setFechaModificacion(OffsetDateTime.now());
        fila.setUsuarioModificacion(usuario);
    }

    void auditarNuevo(TikTokOauthToken token, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        token.setFechaCreacion(ahora);
        token.setUsuarioCreacion(usuario);
        token.setFechaModificacion(ahora);
        token.setUsuarioModificacion(usuario);
    }

    void auditar(TikTokOauthToken token, String usuario) {
        token.setFechaModificacion(OffsetDateTime.now());
        token.setUsuarioModificacion(usuario);
    }
}
