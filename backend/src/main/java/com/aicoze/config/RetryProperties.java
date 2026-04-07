package com.aicoze.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aicoze.retry")
public class RetryProperties {

    private int feishuMaxAttempts = 3;
    private long feishuBackoffMs = 400L;
    private int llmMaxAttempts = 3;
    private long llmBackoffMs = 600L;

    public int getFeishuMaxAttempts() {
        return Math.max(1, feishuMaxAttempts);
    }

    public void setFeishuMaxAttempts(int feishuMaxAttempts) {
        this.feishuMaxAttempts = feishuMaxAttempts;
    }

    public long getFeishuBackoffMs() {
        return Math.max(0L, feishuBackoffMs);
    }

    public void setFeishuBackoffMs(long feishuBackoffMs) {
        this.feishuBackoffMs = feishuBackoffMs;
    }

    public int getLlmMaxAttempts() {
        return Math.max(1, llmMaxAttempts);
    }

    public void setLlmMaxAttempts(int llmMaxAttempts) {
        this.llmMaxAttempts = llmMaxAttempts;
    }

    public long getLlmBackoffMs() {
        return Math.max(0L, llmBackoffMs);
    }

    public void setLlmBackoffMs(long llmBackoffMs) {
        this.llmBackoffMs = llmBackoffMs;
    }
}
