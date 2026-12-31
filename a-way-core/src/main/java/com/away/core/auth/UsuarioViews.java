package com.away.core.auth;

import java.util.List;
import java.util.UUID;

public final class UsuarioViews {

    private UsuarioViews() {
    }

    public static class UsuarioView {
        private final UUID id;
        private final String username;
        private final String email;
        private final String displayName;
        private final boolean master;
        private final String estado;
        private final String role;
        private final boolean hasFoto;
        private final boolean segundoFactorActivo;

        public UsuarioView(UUID id, String username, String email, String displayName, boolean master,
                           String estado, String role, boolean hasFoto, boolean segundoFactorActivo) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.displayName = displayName;
            this.master = master;
            this.estado = estado;
            this.role = role;
            this.hasFoto = hasFoto;
            this.segundoFactorActivo = segundoFactorActivo;
        }

        public UUID getId() { return id; }
        public String getUsername() { return username; }
        public String getEmail() { return email; }
        public String getDisplayName() { return displayName; }
        public boolean isMaster() { return master; }
        public String getEstado() { return estado; }
        public String getRole() { return role; }
        public boolean isHasFoto() { return hasFoto; }
        public boolean isSegundoFactorActivo() { return segundoFactorActivo; }
    }

    public static class UsuarioRequest {
        private UUID leagueId;
        private String username;
        private String email;
        private String displayName;
        private String password;
        private String estado;
        private String role;
        private String fotoBase64;
        private String fotoContentType;
        private boolean clearFoto;

        public UUID getLeagueId() { return leagueId; }
        public void setLeagueId(UUID leagueId) { this.leagueId = leagueId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getDisplayName() { return displayName; }
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getEstado() { return estado; }
        public void setEstado(String estado) { this.estado = estado; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
        public String getFotoBase64() { return fotoBase64; }
        public void setFotoBase64(String fotoBase64) { this.fotoBase64 = fotoBase64; }
        public String getFotoContentType() { return fotoContentType; }
        public void setFotoContentType(String fotoContentType) { this.fotoContentType = fotoContentType; }
        public boolean isClearFoto() { return clearFoto; }
        public void setClearFoto(boolean clearFoto) { this.clearFoto = clearFoto; }
    }

    public static class LigasUsuarioView {
        private final String displayName;
        private final String role;
        private final List<LigaAsignadaView> leagues;

        public LigasUsuarioView(String displayName, String role, List<LigaAsignadaView> leagues) {
            this.displayName = displayName;
            this.role = role;
            this.leagues = leagues;
        }

        public String getDisplayName() { return displayName; }
        public String getRole() { return role; }
        public List<LigaAsignadaView> getLeagues() { return leagues; }
    }

    public static class LigaAsignadaView {
        private final UUID id;
        private final String name;
        private final boolean asignada;

        public LigaAsignadaView(UUID id, String name, boolean asignada) {
            this.id = id;
            this.name = name;
            this.asignada = asignada;
        }

        public UUID getId() { return id; }
        public String getName() { return name; }
        public boolean isAsignada() { return asignada; }
    }

    public static class LigasRequest {
        private List<UUID> leagueIds;

        public List<UUID> getLeagueIds() { return leagueIds; }
        public void setLeagueIds(List<UUID> leagueIds) { this.leagueIds = leagueIds; }
    }
}
