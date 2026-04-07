package com.aicoze.controller;

import com.aicoze.entity.AuditLog;
import com.aicoze.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * US-SEC-03：审计记录只读列表。
 */
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditService auditService;

    public AuditLogController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public Page<AuditLog> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        int p = Math.max(0, page);
        int s = Math.min(200, Math.max(1, size));
        return auditService.pageRecent(PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "createdAt")));
    }
}
