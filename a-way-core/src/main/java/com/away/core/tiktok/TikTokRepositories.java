package com.away.core.tiktok;

import com.away.core.auth.League;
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

    Optional<TikTokVideoCola> findByIdLigaAndHashArchivoAndEstadoNot(UUID idLiga, String hashArchivo, String estado);

    long countByIdLigaAndEstadoTiktokAndEstado(UUID idLiga, String estadoTiktok, String estado);
}

interface TikTokOauthTokenRepository extends JpaRepository<TikTokOauthToken, UUID> {

    Optional<TikTokOauthToken> findByIdLigaAndEstado(UUID idLiga, String estado);
}

interface TikTokLeagueRepository extends JpaRepository<League, UUID> {
}
