package com.away.core.tiktok;

import com.away.core.auth.AppUser;
import com.away.core.auth.AppUserRepository;
import com.away.core.auth.League;
import com.away.core.competition.Edition;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.UUID;

@Component
class TikTokAccess {

    private final AppUserRepository users;
    private final TikTokLeagueRepository leagues;
    private final TikTokEditionRepository editions;

    TikTokAccess(AppUserRepository users, TikTokLeagueRepository leagues, TikTokEditionRepository editions) {
        this.users = users;
        this.leagues = leagues;
        this.editions = editions;
    }

    League league(UUID id) {
        return leagues.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
    }

    Edition editionOfLeague(UUID editionId, UUID leagueId) {
        Edition edition = editions.findWithLeagueById(editionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La edición no existe"));
        if (!edition.getLeague().getId().equals(leagueId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La edición no pertenece a la liga");
        }
        if ("ELIMINADO".equals(edition.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La edición no está disponible");
        }
        return edition;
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
                        && ("ADMINISTRATIVO".equals(membership.getRole())
                                || "ASISTENTE".equals(membership.getRole())));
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

    void auditarNuevo(TikTokCarga carga, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        carga.setFechaCreacion(ahora);
        carga.setUsuarioCreacion(usuario);
        carga.setFechaModificacion(ahora);
        carga.setUsuarioModificacion(usuario);
    }

    void auditar(TikTokCarga carga, String usuario) {
        carga.setFechaModificacion(OffsetDateTime.now());
        carga.setUsuarioModificacion(usuario);
    }

    void auditarNuevo(TikTokTrabajoEnvio trabajo, String usuario) {
        OffsetDateTime ahora = OffsetDateTime.now();
        trabajo.setFechaCreacion(ahora);
        trabajo.setUsuarioCreacion(usuario);
        trabajo.setFechaModificacion(ahora);
        trabajo.setUsuarioModificacion(usuario);
    }

    void auditar(TikTokTrabajoEnvio trabajo, String usuario) {
        trabajo.setFechaModificacion(OffsetDateTime.now());
        trabajo.setUsuarioModificacion(usuario);
    }
}
