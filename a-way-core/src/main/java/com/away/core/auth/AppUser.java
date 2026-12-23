package com.away.core.auth;

import javax.persistence.Basic;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.OneToMany;
import javax.persistence.Table;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String username;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(length = 255)
    private String email;

    @Column(name = "clave_temporal", nullable = false)
    private boolean claveTemporal;

    @Column(name = "hash_clave_temporal", length = 255)
    private String hashClaveTemporal;

    @Column(name = "fecha_vence_clave_temporal")
    private OffsetDateTime fechaVenceClaveTemporal;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(nullable = false)
    private boolean master;

    @Column(nullable = false, length = 20)
    private String estado;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "foto")
    private byte[] foto;

    @Column(name = "foto_content_type", length = 80)
    private String fotoContentType;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "fecha_modificacion", nullable = false)
    private OffsetDateTime fechaModificacion;

    @Column(name = "usuario_creacion", nullable = false, updatable = false, length = 80)
    private String usuarioCreacion;

    @Column(name = "usuario_modificacion", nullable = false, length = 80)
    private String usuarioModificacion;

    @OneToMany(mappedBy = "user")
    private List<LeagueMembership> memberships = new ArrayList<>();

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getEmail() {
        return email;
    }

    public boolean isClaveTemporal() {
        return claveTemporal;
    }

    public String getHashClaveTemporal() {
        return hashClaveTemporal;
    }

    public OffsetDateTime getFechaVenceClaveTemporal() {
        return fechaVenceClaveTemporal;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isMaster() {
        return master;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setClaveTemporal(boolean claveTemporal) {
        this.claveTemporal = claveTemporal;
    }

    public void setHashClaveTemporal(String hashClaveTemporal) {
        this.hashClaveTemporal = hashClaveTemporal;
    }

    public void setFechaVenceClaveTemporal(OffsetDateTime fechaVenceClaveTemporal) {
        this.fechaVenceClaveTemporal = fechaVenceClaveTemporal;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void setMaster(boolean master) {
        this.master = master;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public byte[] getFoto() {
        return foto;
    }

    public void setFoto(byte[] foto) {
        this.foto = foto;
    }

    public String getFotoContentType() {
        return fotoContentType;
    }

    public void setFotoContentType(String fotoContentType) {
        this.fotoContentType = fotoContentType;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public OffsetDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    public void setFechaModificacion(OffsetDateTime fechaModificacion) {
        this.fechaModificacion = fechaModificacion;
    }

    public String getUsuarioCreacion() {
        return usuarioCreacion;
    }

    public void setUsuarioCreacion(String usuarioCreacion) {
        this.usuarioCreacion = usuarioCreacion;
    }

    public String getUsuarioModificacion() {
        return usuarioModificacion;
    }

    public void setUsuarioModificacion(String usuarioModificacion) {
        this.usuarioModificacion = usuarioModificacion;
    }

    public List<LeagueMembership> getMemberships() {
        return memberships;
    }
}
