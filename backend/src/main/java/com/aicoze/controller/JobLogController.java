package com.aicoze.controller;

import com.aicoze.entity.JobExecutionLog;
import com.aicoze.service.JobLogService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * US-OBS-02：任务执行历史查询。
 */
@RestController
@RequestMapping("/api/job-logs")
public class JobLogController {

    private final JobLogService jobLogService;

    public JobLogController(JobLogService jobLogService) {
        this.jobLogService = jobLogService;
    }

    @GetMapping
    public Page<JobExecutionLog> list(
            @RequestParam Long agentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int p = Math.max(0, page);
        int s = Math.min(100, Math.max(1, size));
        return jobLogService.pageByAgent(agentId, PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "startedAt")));
    }
}
