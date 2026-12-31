package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PlanSuscripcionRepository extends JpaRepository<PlanSuscripcion, UUID> {

    @Query("select p from PlanSuscripcion p where p.estado <> 'ELIMINADO' "
            + "and (:estado = '' or p.estado = :estado) "
            + "and (:nombre = '' or lower(p.nombre) like :nombre) "
            + "order by p.orden, p.nombre")
    List<PlanSuscripcion> buscar(@Param("nombre") String nombre, @Param("estado") String estado);

    @Query("select count(p) from PlanSuscripcion p where p.estado <> 'ELIMINADO' "
            + "and lower(p.nombre) = lower(:nombre)")
    long contarNombre(@Param("nombre") String nombre);

    @Query("select count(p) from PlanSuscripcion p where p.estado <> 'ELIMINADO' "
            + "and lower(p.nombre) = lower(:nombre) "
            + "and p.id <> :excepto")
    long contarNombreExcepto(@Param("nombre") String nombre, @Param("excepto") UUID excepto);

    List<PlanSuscripcion> findByEstadoOrderByOrdenAscNombreAsc(String estado);
}
