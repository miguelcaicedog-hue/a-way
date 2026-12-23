package com.away.core.competition;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class SancionesEquipoViews {

    private SancionesEquipoViews() {
    }

    public static class PanelView {
        private final List<GrupoView> grupos;
        private final List<EquipoView> equipos;

        public PanelView(List<GrupoView> grupos, List<EquipoView> equipos) {
            this.grupos = grupos;
            this.equipos = equipos;
        }

        public List<GrupoView> getGrupos() {
            return grupos;
        }

        public List<EquipoView> getEquipos() {
            return equipos;
        }
    }

    public static class GrupoView {
        private final UUID id;
        private final String nombre;

        public GrupoView(UUID id, String nombre) {
            this.id = id;
            this.nombre = nombre;
        }

        public UUID getId() {
            return id;
        }

        public String getNombre() {
            return nombre;
        }
    }

    public static class EquipoView {
        private final UUID teamId;
        private final String equipo;
        private final UUID groupId;
        private final String grupo;
        private final int puntos;
        private final int goles;

        public EquipoView(UUID teamId, String equipo, UUID groupId, String grupo, int puntos, int goles) {
            this.teamId = teamId;
            this.equipo = equipo;
            this.groupId = groupId;
            this.grupo = grupo;
            this.puntos = puntos;
            this.goles = goles;
        }

        public UUID getTeamId() {
            return teamId;
        }

        public String getEquipo() {
            return equipo;
        }

        public UUID getGroupId() {
            return groupId;
        }

        public String getGrupo() {
            return grupo;
        }

        public int getPuntos() {
            return puntos;
        }

        public int getGoles() {
            return goles;
        }
    }

    public static class DetalleView {
        private final UUID teamId;
        private final String equipo;
        private final String grupo;
        private final List<SancionView> sanciones;

        public DetalleView(UUID teamId, String equipo, String grupo, List<SancionView> sanciones) {
            this.teamId = teamId;
            this.equipo = equipo;
            this.grupo = grupo;
            this.sanciones = sanciones;
        }

        public UUID getTeamId() {
            return teamId;
        }

        public String getEquipo() {
            return equipo;
        }

        public String getGrupo() {
            return grupo;
        }

        public List<SancionView> getSanciones() {
            return sanciones;
        }
    }

    public static class SancionView {
        private final UUID id;
        private final String tipo;
        private final String etiqueta;
        private final int puntos;
        private final int goles;
        private final String motivo;
        private final LocalDate fecha;

        public SancionView(UUID id, String tipo, String etiqueta, int puntos, int goles, String motivo, LocalDate fecha) {
            this.id = id;
            this.tipo = tipo;
            this.etiqueta = etiqueta;
            this.puntos = puntos;
            this.goles = goles;
            this.motivo = motivo;
            this.fecha = fecha;
        }

        public UUID getId() {
            return id;
        }

        public String getTipo() {
            return tipo;
        }

        public String getEtiqueta() {
            return etiqueta;
        }

        public int getPuntos() {
            return puntos;
        }

        public int getGoles() {
            return goles;
        }

        public String getMotivo() {
            return motivo;
        }

        public LocalDate getFecha() {
            return fecha;
        }
    }

    public static class AgregarRequest {
        private UUID categoryId;
        private UUID teamId;
        private String tipo;
        private Integer puntos;
        private Integer goles;
        private String motivo;

        public UUID getCategoryId() {
            return categoryId;
        }

        public void setCategoryId(UUID categoryId) {
            this.categoryId = categoryId;
        }

        public UUID getTeamId() {
            return teamId;
        }

        public void setTeamId(UUID teamId) {
            this.teamId = teamId;
        }

        public String getTipo() {
            return tipo;
        }

        public void setTipo(String tipo) {
            this.tipo = tipo;
        }

        public Integer getPuntos() {
            return puntos;
        }

        public void setPuntos(Integer puntos) {
            this.puntos = puntos;
        }

        public Integer getGoles() {
            return goles;
        }

        public void setGoles(Integer goles) {
            this.goles = goles;
        }

        public String getMotivo() {
            return motivo;
        }

        public void setMotivo(String motivo) {
            this.motivo = motivo;
        }
    }
}
