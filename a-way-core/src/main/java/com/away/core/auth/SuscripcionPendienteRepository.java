package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SuscripcionPendienteRepository extends JpaRepository<SuscripcionPendiente, UUID> {

    String VISTA = "select new com.away.core.auth.SuscripcionPendiente("
            + "p.id, p.idPlanSuscripcion, p.nombres, p.cedula, p.correo, p.nombreLiga, p.nombreUsuario, "
            + "p.hashClave, p.metodoPago, p.precio, p.periodoVigencia, p.numeroComprobante, p.montoDeclarado, "
            + "p.reciboTipo, p.reciboNombre, p.hashToken, p.fechaVenceToken, p.fechaCreacion, p.fechaModificacion, "
            + "p.usuarioCreacion, p.usuarioModificacion, p.estado) from SuscripcionPendiente p ";

    @Query(VISTA + "where p.estado <> 'ELIMINADO' and lower(p.correo) = lower(:correo)")
    Optional<SuscripcionPendiente> buscarVigentePorCorreo(@Param("correo") String correo);

    @Query(VISTA + "where p.estado <> 'ELIMINADO' and lower(p.cedula) = lower(:cedula)")
    Optional<SuscripcionPendiente> buscarVigentePorCedula(@Param("cedula") String cedula);

    @Query(VISTA + "where p.estado <> 'ELIMINADO' and lower(p.nombreUsuario) = lower(:usuario)")
    Optional<SuscripcionPendiente> buscarVigentePorUsuario(@Param("usuario") String usuario);
}
