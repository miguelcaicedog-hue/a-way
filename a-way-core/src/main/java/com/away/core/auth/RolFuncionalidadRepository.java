package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RolFuncionalidadRepository extends JpaRepository<RolFuncionalidad, UUID> {

    List<RolFuncionalidad> findByIdLigaAndRolAndEstado(UUID idLiga, String rol, String estado);
}
