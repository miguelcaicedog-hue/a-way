package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SuscripcionPendienteRepository extends JpaRepository<SuscripcionPendiente, UUID> {

    @Query("select p from SuscripcionPendiente p where p.estado <> 'ELIMINADO' and lower(p.correo) = lower(:correo)")
    Optional<SuscripcionPendiente> buscarVigentePorCorreo(@Param("correo") String correo);

    @Query("select p from SuscripcionPendiente p where p.estado <> 'ELIMINADO' and lower(p.cedula) = lower(:cedula)")
    Optional<SuscripcionPendiente> buscarVigentePorCedula(@Param("cedula") String cedula);

    @Query("select p from SuscripcionPendiente p where p.estado <> 'ELIMINADO' and lower(p.nombreUsuario) = lower(:usuario)")
    Optional<SuscripcionPendiente> buscarVigentePorUsuario(@Param("usuario") String usuario);
}
