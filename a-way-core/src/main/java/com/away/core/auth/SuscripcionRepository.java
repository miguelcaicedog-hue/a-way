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

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' "
            + "and (:liga = '' or lower(s.nombreLiga) like :liga) "
            + "and (:cedula = '' or lower(s.cedula) like :cedula) "
            + "and (:correo = '' or lower(s.correo) like :correo) "
            + "and (:filtrarValidado = false or ("
            + ":validado = true and not exists ("
            + "select 1 from PagoSuscripcion p where p.idSuscripcion = s.id and p.estado <> 'ELIMINADO' "
            + "and p.reciboValidado = false and p.reciboRechazado = false) "
            + "and exists ("
            + "select 1 from PagoSuscripcion p2 where p2.idSuscripcion = s.id and p2.estado <> 'ELIMINADO')"
            + ") or ("
            + ":validado = false and exists ("
            + "select 1 from PagoSuscripcion p3 where p3.idSuscripcion = s.id and p3.estado <> 'ELIMINADO' "
            + "and p3.reciboValidado = false and p3.reciboRechazado = false)"
            + ")) "
            + "order by s.fechaCreacion desc")
    List<Suscripcion> buscar(@Param("liga") String liga,
                             @Param("cedula") String cedula,
                             @Param("correo") String correo,
                             @Param("filtrarValidado") boolean filtrarValidado,
                             @Param("validado") boolean validado);

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' and lower(s.correo) = lower(:correo)")
    Optional<Suscripcion> buscarVigentePorCorreo(@Param("correo") String correo);

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' and lower(s.cedula) = lower(:cedula)")
    Optional<Suscripcion> buscarVigentePorCedula(@Param("cedula") String cedula);

    @Query("select s from Suscripcion s where s.estado <> 'ELIMINADO' and lower(s.nombreUsuario) = lower(:usuario)")
    Optional<Suscripcion> buscarVigentePorUsuario(@Param("usuario") String usuario);

    @Query("select s from Suscripcion s where s.idLiga = :idLiga and s.estado <> 'ELIMINADO' order by s.fechaCreacion desc")
    List<Suscripcion> buscarPorLiga(@Param("idLiga") UUID idLiga);

    @Query("select s from Suscripcion s where s.estado = 'ACTIVO'")
    List<Suscripcion> buscarActivas();
}
