package com.away.core.auth;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public class PlanSuscripcionViews {

    private PlanSuscripcionViews() {
    }

    public static class PlanRequest {
        @NotBlank
        @Size(max = 80)
        private String nombre;
        @NotBlank
        private String periodoVigencia;
        @NotNull
        @DecimalMin("0.00")
        private BigDecimal precio;
        @NotNull
        @Min(1)
        private Integer orden;
        @NotBlank
        private String estado;

        public String getNombre() {
            return nombre;
        }

        public void setNombre(String nombre) {
            this.nombre = nombre;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public void setPeriodoVigencia(String periodoVigencia) {
            this.periodoVigencia = periodoVigencia;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public void setPrecio(BigDecimal precio) {
            this.precio = precio;
        }

        public Integer getOrden() {
            return orden;
        }

        public void setOrden(Integer orden) {
            this.orden = orden;
        }

        public String getEstado() {
            return estado;
        }

        public void setEstado(String estado) {
            this.estado = estado;
        }
    }

    public static class PlanView {
        private final UUID id;
        private final String nombre;
        private final String periodoVigencia;
        private final BigDecimal precio;
        private final Integer orden;
        private final String estado;

        PlanView(UUID id, String nombre, String periodoVigencia, BigDecimal precio, Integer orden, String estado) {
            this.id = id;
            this.nombre = nombre;
            this.periodoVigencia = periodoVigencia;
            this.precio = precio;
            this.orden = orden;
            this.estado = estado;
        }

        public UUID getId() {
            return id;
        }

        public String getNombre() {
            return nombre;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public Integer getOrden() {
            return orden;
        }

        public String getEstado() {
            return estado;
        }
    }
}
