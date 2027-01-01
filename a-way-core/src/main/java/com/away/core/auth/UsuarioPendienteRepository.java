package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioPendienteRepository extends JpaRepository<UsuarioPendiente, UUID> {

    @Query("select p from UsuarioPendiente p where p.estado = 'ACTIVO' and lower(p.correo) = lower(:correo)")
    Optional<UsuarioPendiente> buscarActivoPorCorreo(@Param("correo") String correo);

    @Query("select p from UsuarioPendiente p where p.estado = 'ACTIVO' and p.idLiga = :idLiga order by p.fechaCreacion desc")
    List<UsuarioPendiente> buscarActivosPorLiga(@Param("idLiga") UUID idLiga);
}
