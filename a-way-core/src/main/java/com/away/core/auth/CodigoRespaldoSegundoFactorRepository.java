package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CodigoRespaldoSegundoFactorRepository extends JpaRepository<CodigoRespaldoSegundoFactor, UUID> {

    List<CodigoRespaldoSegundoFactor> findByIdSegundoFactorAndEstadoAndUsadoFalse(UUID idSegundoFactor, String estado);

    List<CodigoRespaldoSegundoFactor> findByIdSegundoFactorAndEstado(UUID idSegundoFactor, String estado);
}
