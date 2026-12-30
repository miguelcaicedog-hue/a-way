package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SegundoFactorRepository extends JpaRepository<SegundoFactor, UUID> {

    Optional<SegundoFactor> findByIdUsuario(UUID idUsuario);
}
