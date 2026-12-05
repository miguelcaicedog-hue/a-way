package com.away.core.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RolMenuRepository extends JpaRepository<RolMenu, UUID> {

    List<RolMenu> findByRolAndEstado(String rol, String estado);
}
