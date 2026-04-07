package com.aicoze.repository;

import com.aicoze.entity.JobExecutionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobExecutionLogRepository extends JpaRepository<JobExecutionLog, Long> {

    Page<JobExecutionLog> findByAgentIdOrderByStartedAtDesc(Long agentId, Pageable pageable);
}
