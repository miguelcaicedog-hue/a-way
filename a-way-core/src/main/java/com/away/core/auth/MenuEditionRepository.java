package com.away.core.auth;

import com.away.core.competition.Edition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MenuEditionRepository extends JpaRepository<Edition, UUID> {
}
