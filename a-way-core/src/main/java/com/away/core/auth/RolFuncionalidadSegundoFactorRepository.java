package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RolFuncionalidadSegundoFactorRepository extends JpaRepository<RolFuncionalidadSegundoFactor, UUID> {

    List<RolFuncionalidadSegundoFactor> findByIdLigaAndRolAndEstado(UUID idLiga, String rol, String estado);

    List<RolFuncionalidadSegundoFactor> findByIdLigaIsNullAndRolAndEstado(String rol, String estado);
}
