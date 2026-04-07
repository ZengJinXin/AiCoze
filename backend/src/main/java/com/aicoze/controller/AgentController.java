package com.aicoze.controller;

import com.aicoze.dto.AgentConfigDto;
import com.aicoze.dto.AgentCreateRequest;
import com.aicoze.dto.AgentUpdateRequest;
import com.aicoze.dto.NewsDigestRequest;
import com.aicoze.dto.NewsDigestResponse;
import com.aicoze.dto.OutboundPushPreviewResponse;
import com.aicoze.dto.TryChatRequest;
import com.aicoze.dto.TryChatResponse;
import com.aicoze.service.AgentConfigService;
import com.aicoze.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/agents")
@Validated
public class AgentController {

    private final AgentConfigService agentConfigService;
    private final AuditService auditService;

    public AgentController(AgentConfigService agentConfigService, AuditService auditService) {
        this.agentConfigService = agentConfigService;
        this.auditService = auditService;
    }

    @GetMapping
    public List<AgentConfigDto> list() {
        return agentConfigService.list();
    }

    @GetMapping("/{id}")
    public AgentConfigDto get(@PathVariable Long id) {
        return agentConfigService.get(id);
    }

    /** 合并全局与本智能体后的外发目标列表（与试跑/简报推送一致），用于 UI 预览 */
    @GetMapping("/{id}/push-preview")
    public OutboundPushPreviewResponse pushPreview(@PathVariable Long id) {
        return agentConfigService.pushPreview(id);
    }

    @PostMapping
    public ResponseEntity<AgentConfigDto> create(@Valid @RequestBody AgentCreateRequest request) {
        AgentConfigDto created = agentConfigService.create(request);
        auditService.record(
                "AGENT_CREATE",
                "Agent",
                String.valueOf(created.getId()),
                "name=" + created.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public AgentConfigDto update(@PathVariable Long id, @Valid @RequestBody AgentUpdateRequest request) {
        AgentConfigDto updated = agentConfigService.update(id, request);
        auditService.record(
                "AGENT_UPDATE",
                "Agent",
                String.valueOf(id),
                "name=" + updated.getName()
        );
        return updated;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        agentConfigService.delete(id);
        auditService.record("AGENT_DELETE", "Agent", String.valueOf(id), null);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/try")
    public TryChatResponse tryChat(@PathVariable Long id, @Valid @RequestBody TryChatRequest request) {
        boolean deliver = Boolean.TRUE.equals(request.getDeliverToFeishu());
        return agentConfigService.tryChat(id, request.getUserMessage(), deliver);
    }

    @PostMapping("/{id}/news-digest")
    public NewsDigestResponse newsDigest(
            @PathVariable Long id,
            @RequestBody(required = false) NewsDigestRequest request
    ) {
        String raw = request == null ? null : request.getRawSnippets();
        boolean deliver = request != null && Boolean.TRUE.equals(request.getDeliverToFeishu());
        return agentConfigService.newsDigest(id, raw, deliver);
    }
}
