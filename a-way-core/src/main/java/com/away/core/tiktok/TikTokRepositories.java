package com.away.core.tiktok;

import com.away.core.auth.League;
import com.away.core.competition.Edition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface TikTokVideoColaRepository extends JpaRepository<TikTokVideoCola, UUID> {

    @Query("select v from TikTokVideoCola v where v.idLiga = :ligaId and v.estado <> 'ELIMINADO' "
            + "order by v.fechaCreacion asc, v.nombreArchivo asc")
    List<TikTokVideoCola> listarPorLiga(@Param("ligaId") UUID ligaId);

    @Query("select v from TikTokVideoCola v where v.idLiga = :ligaId and v.idEdicion = :edicionId "
            + "and v.estado <> 'ELIMINADO' order by v.fechaCreacion asc, v.nombreArchivo asc")
    List<TikTokVideoCola> listarPorLigaYEdicion(@Param("ligaId") UUID ligaId, @Param("edicionId") UUID edicionId);

    @Query("select v from TikTokVideoCola v where v.idTiktokCarga = :cargaId and v.estado <> 'ELIMINADO' "
            + "order by v.fechaCreacion asc, v.nombreArchivo asc")
    List<TikTokVideoCola> listarPorCarga(@Param("cargaId") UUID cargaId);

    Optional<TikTokVideoCola> findByIdLigaAndIdEdicionAndHashArchivoAndEstadoNot(
            UUID idLiga, UUID idEdicion, String hashArchivo, String estado);

    long countByIdLigaAndEstadoTiktokAndEstado(UUID idLiga, String estadoTiktok, String estado);
}

interface TikTokCargaRepository extends JpaRepository<TikTokCarga, UUID> {

    @Query("select c from TikTokCarga c where c.idLiga = :ligaId and c.idEdicion = :edicionId "
            + "and c.estado <> 'ELIMINADO' order by c.fechaCreacion desc")
    List<TikTokCarga> listarPorLigaYEdicion(@Param("ligaId") UUID ligaId, @Param("edicionId") UUID edicionId);
}

interface TikTokTrabajoEnvioRepository extends JpaRepository<TikTokTrabajoEnvio, UUID> {

    @Query("select t from TikTokTrabajoEnvio t where t.idTiktokCarga = :cargaId and t.estado <> 'ELIMINADO' "
            + "and t.estadoTrabajo in ('CORRIENDO', 'PAUSADO')")
    Optional<TikTokTrabajoEnvio> findActivoPorCarga(@Param("cargaId") UUID cargaId);

    @Query("select t from TikTokTrabajoEnvio t where t.idTiktokCarga = :cargaId and t.estado <> 'ELIMINADO' "
            + "order by t.fechaCreacion desc")
    List<TikTokTrabajoEnvio> listarPorCarga(@Param("cargaId") UUID cargaId);

    @Query("select t from TikTokTrabajoEnvio t where t.estado <> 'ELIMINADO' and t.estadoTrabajo = 'CORRIENDO'")
    List<TikTokTrabajoEnvio> listarCorriendo();
}

interface TikTokOauthTokenRepository extends JpaRepository<TikTokOauthToken, UUID> {

    Optional<TikTokOauthToken> findByIdLigaAndEstado(UUID idLiga, String estado);
}

interface TikTokLeagueRepository extends JpaRepository<League, UUID> {
}

interface TikTokEditionRepository extends JpaRepository<Edition, UUID> {

    @Query("select e from Edition e join fetch e.league where e.id = :id")
    Optional<Edition> findWithLeagueById(@Param("id") UUID id);
}
