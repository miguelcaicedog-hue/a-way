package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeagueMembershipRepository extends JpaRepository<LeagueMembership, UUID> {

    Optional<LeagueMembership> findByUser_IdAndLeague_Id(UUID userId, UUID leagueId);

    @Query("select m from LeagueMembership m join fetch m.league where m.user.id = :userId")
    List<LeagueMembership> listarPorUsuario(@Param("userId") UUID userId);

    @Query("select m from LeagueMembership m join fetch m.user where m.league.id = :leagueId")
    List<LeagueMembership> listarPorLiga(@Param("leagueId") UUID leagueId);
}
