package com.aicoze.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * DeepSeek 官方 OpenAI 兼容接口，见 https://api-docs.deepseek.com/zh-cn/
 */
@ConfigurationProperties(prefix = "aicoze.llm")
public class LlmProperties {

    /** 例如 https://api.deepseek.com/v1 */
    private String baseUrl = "https://api.deepseek.com/v1";
    private String apiKey = "";
    private String defaultModel = "deepseek-chat";

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }
}
