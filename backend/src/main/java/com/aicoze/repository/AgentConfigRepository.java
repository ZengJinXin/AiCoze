package com.aicoze.repository;

import com.aicoze.entity.AgentConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgentConfigRepository extends JpaRepository<AgentConfig, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    Optional<AgentConfig> findByName(String name);

    List<AgentConfig> findByScheduleEnabledIsTrue();
}
