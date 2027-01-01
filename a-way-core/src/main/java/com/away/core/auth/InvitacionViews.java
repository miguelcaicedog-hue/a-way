package com.away.core.auth;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class InvitacionViews {

    private InvitacionViews() {
    }

    public static class IdentificarRequest {
        private String identificador;

        public String getIdentificador() {
            return identificador;
        }

        public void setIdentificador(String identificador) {
            this.identificador = identificador;
        }
    }

    public static class IdentificarView {
        private final String siguiente;

        public IdentificarView(String siguiente) {
            this.siguiente = siguiente;
        }

        public String getSiguiente() {
            return siguiente;
        }
    }

    public static class InvitacionRequest {
        private String correo;
        private String token;

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }
    }

    public static class PerfilPendienteView {
        private final boolean perfilPendiente;

        public PerfilPendienteView(boolean perfilPendiente) {
            this.perfilPendiente = perfilPendiente;
        }

        public boolean isPerfilPendiente() {
            return perfilPendiente;
        }
    }

    public static class CompletarRequest {
        private String nombre;
        private String alias;
        private String clave;

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public String getAlias() {
            return alias;
        }

        public void setAlias(String alias) {
            this.alias = alias;
        }

        public String getClave() {
            return clave;
        }

        public void setClave(String clave) {
            this.clave = clave;
        }
    }

    public static class AltaRequest {
        private String correo;
        private UUID leagueId;

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }

        public UUID getLeagueId() {
            return leagueId;
        }

        public void setLeagueId(UUID leagueId) {
            this.leagueId = leagueId;
        }
    }

    public static class AltaView {
        private final String tipo;
        private final String mensaje;

        public AltaView(String tipo, String mensaje) {
            this.tipo = tipo;
            this.mensaje = mensaje;
        }

        public String getTipo() {
            return tipo;
        }

        public String getMensaje() {
            return mensaje;
        }
    }

    public static class PendienteView {
        private final UUID id;
        private final String correo;
        private final OffsetDateTime fechaVenceToken;

        public PendienteView(UUID id, String correo, OffsetDateTime fechaVenceToken) {
            this.id = id;
            this.correo = correo;
            this.fechaVenceToken = fechaVenceToken;
        }

        public UUID getId() {
            return id;
        }

        public String getCorreo() {
            return correo;
        }

        public OffsetDateTime getFechaVenceToken() {
            return fechaVenceToken;
        }
    }

    public static class UsuarioLigaView {
        private final UUID id;
        private final String username;
        private final String email;
        private final String displayName;
        private final String role;
        private final String estado;

        public UsuarioLigaView(UUID id, String username, String email, String displayName, String role, String estado) {
            this.id = id;
            this.username = username;
            this.email = email;
            this.displayName = displayName;
            this.role = role;
            this.estado = estado;
        }

        public UUID getId() {
            return id;
        }

        public String getUsername() {
            return username;
        }

        public String getEmail() {
            return email;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getRole() {
            return role;
        }

        public String getEstado() {
            return estado;
        }
    }

    public static class ListaView {
        private final List<PendienteView> pendientes;
        private final List<UsuarioLigaView> usuarios;

        public ListaView(List<PendienteView> pendientes, List<UsuarioLigaView> usuarios) {
            this.pendientes = pendientes;
            this.usuarios = usuarios;
        }

        public List<PendienteView> getPendientes() {
            return pendientes;
        }

        public List<UsuarioLigaView> getUsuarios() {
            return usuarios;
        }
    }
}
