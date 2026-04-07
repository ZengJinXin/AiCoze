package com.aicoze.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 生产环境可开启 API Key 鉴权；本地默认关闭。见 docs/PRODUCT_BACKLOG_AND_ACCEPTANCE.md US-SEC-01。
 */
@ConfigurationProperties(prefix = "aicoze.security")
public class SecurityProperties {

    /** 为 true 时除 /api/health 外 /api/** 须带 X-Api-Key 或 Authorization: Bearer */
    private boolean enabled = false;

    /** 与请求头 X-Api-Key 或 Bearer 完全一致 */
    private String apiKey = "";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }
}
