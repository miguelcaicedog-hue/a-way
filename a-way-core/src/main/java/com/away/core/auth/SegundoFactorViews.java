package com.away.core.auth;

import java.util.List;

public final class SegundoFactorViews {

    private SegundoFactorViews() {
    }

    public static class EstadoView {
        private final boolean activo;
        private final boolean pendiente;

        public EstadoView(boolean activo, boolean pendiente) {
            this.activo = activo;
            this.pendiente = pendiente;
        }

        public boolean isActivo() {
            return activo;
        }

        public boolean isPendiente() {
            return pendiente;
        }
    }

    public static class InicioView {
        private final String secreto;
        private final String uri;

        public InicioView(String secreto, String uri) {
            this.secreto = secreto;
            this.uri = uri;
        }

        public String getSecreto() {
            return secreto;
        }

        public String getUri() {
            return uri;
        }
    }

    public static class CodigosView {
        private final List<String> codigos;

        public CodigosView(List<String> codigos) {
            this.codigos = codigos;
        }

        public List<String> getCodigos() {
            return codigos;
        }
    }

    public static class CodigoRequest {
        private String codigo;

        public String getCodigo() {
            return codigo;
        }

        public void setCodigo(String codigo) {
            this.codigo = codigo;
        }
    }

    public static class ClaveCodigoRequest {
        private String clave;
        private String codigo;

        public String getClave() {
            return clave;
        }

        public void setClave(String clave) {
            this.clave = clave;
        }

        public String getCodigo() {
            return codigo;
        }

        public void setCodigo(String codigo) {
            this.codigo = codigo;
        }
    }

    public static class PendienteLogin {
        private final boolean requiereSegundoFactor;

        public PendienteLogin() {
            this.requiereSegundoFactor = true;
        }

        public boolean isRequiereSegundoFactor() {
            return requiereSegundoFactor;
        }
    }
}
