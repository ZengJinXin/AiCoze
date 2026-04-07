package com.aicoze.service;

import com.aicoze.entity.JobExecutionLog;
import com.aicoze.repository.JobExecutionLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * US-OBS-02：任务日志独立事务落库。
 */
@Service
public class JobLogService {

    private final JobExecutionLogRepository repository;
    private final ObjectMapper objectMapper;

    public JobLogService(JobExecutionLogRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordNewsDigest(
            long agentId,
            Instant startedAt,
            String status,
            boolean deliveryRequested,
            int deliveredCount,
            String errorSummary,
            JsonNode rawUsage
    ) {
        JobExecutionLog row = new JobExecutionLog();
        row.setAgentId(agentId);
        row.setJobType("NEWS_DIGEST");
        row.setStatus(status);
        row.setStartedAt(startedAt);
        row.setFinishedAt(Instant.now());
        row.setDeliveryRequested(deliveryRequested);
        row.setDeliveredCount(deliveredCount);
        row.setErrorSummary(truncate(errorSummary, 2000));
        if (rawUsage != null) {
            try {
                row.setTokenUsageJson(objectMapper.writeValueAsString(rawUsage));
            } catch (JsonProcessingException e) {
                row.setTokenUsageJson(null);
            }
        }
        repository.save(row);
    }

    @Transactional(readOnly = true)
    public Page<JobExecutionLog> pageByAgent(Long agentId, Pageable pageable) {
        return repository.findByAgentIdOrderByStartedAtDesc(agentId, pageable);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        if (s.length() <= max) {
            return s;
        }
        return s.substring(0, max) + "...(truncated)";
    }
}
