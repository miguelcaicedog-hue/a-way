package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PagoSuscripcionRepository extends JpaRepository<PagoSuscripcion, UUID> {

    @Query("select p from PagoSuscripcion p where p.idSuscripcion = :idSuscripcion and p.estado <> 'ELIMINADO' "
            + "order by p.fechaCreacion desc")
    List<PagoSuscripcion> buscarPorSuscripcion(@Param("idSuscripcion") UUID idSuscripcion);

    @Query("select p from PagoSuscripcion p where p.id = :id and p.idSuscripcion = :idSuscripcion and p.estado <> 'ELIMINADO'")
    Optional<PagoSuscripcion> buscarDeSuscripcion(@Param("idSuscripcion") UUID idSuscripcion, @Param("id") UUID id);

    @Query("select p from PagoSuscripcion p, Suscripcion s where p.idSuscripcion = s.id "
            + "and p.estado <> 'ELIMINADO' and p.reciboValidado = false and p.reciboRechazado = false "
            + "and s.estado <> 'ELIMINADO' "
            + "order by p.fechaCreacion asc")
    List<PagoSuscripcion> buscarPendientes();

    @Query("select p from PagoSuscripcion p, Suscripcion s where p.idSuscripcion = s.id "
            + "and p.estado <> 'ELIMINADO' and s.estado <> 'ELIMINADO' "
            + "order by p.fechaCreacion desc")
    List<PagoSuscripcion> buscarTodos();
}
