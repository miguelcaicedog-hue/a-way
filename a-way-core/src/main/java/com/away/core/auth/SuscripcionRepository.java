package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SuscripcionRepository extends JpaRepository<Suscripcion, UUID> {

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' order by s.fechaCreacion desc")
    List<Suscripcion> listarVigentes();

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' and lower(s.correo) = lower(:correo)")
    Optional<Suscripcion> buscarVigentePorCorreo(@Param("correo") String correo);

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' and lower(s.cedula) = lower(:cedula)")
    Optional<Suscripcion> buscarVigentePorCedula(@Param("cedula") String cedula);

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' and lower(s.nombreUsuario) = lower(:usuario)")
    Optional<Suscripcion> buscarVigentePorUsuario(@Param("usuario") String usuario);
}
