package com.aicoze.service;

import com.aicoze.entity.AuditLog;
import com.aicoze.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * US-SEC-03：写操作审计。
 */
@Service
public class AuditService {

    private static final String DEFAULT_ACTOR = "api";

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String resourceType, String resourceId, String detail) {
        AuditLog log = new AuditLog();
        log.setActor(DEFAULT_ACTOR);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setDetail(truncate(detail, 2000));
        log.setCreatedAt(Instant.now());
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> pageRecent(Pageable pageable) {
        return repository.findAllByOrderByCreatedAtDesc(pageable);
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
