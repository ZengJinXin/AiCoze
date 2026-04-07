package com.aicoze.dto;

import java.util.List;

/**
 * 更新系统配置。仅当 updateDeepseekApiKey 为 true 时才会写入 deepseekApiKey（空字符串表示清除）。
 * globalFeishuTargets / globalDingTalkTargets 非 null 时整表替换对应系统级 Webhook；为 null 时不改该表。
 */
public class AppSettingsUpdateDto {

    private String deepseekBaseUrl;
    private String defaultModel;
    private Boolean updateDeepseekApiKey;
    private String deepseekApiKey;
    /** 为 true 时写入或清除库中钉钉 Client ID/Secret（与 env 二选一优先使用 env） */
    private Boolean updateDingTalkOpenApiCredentials;
    private String dingTalkAppKey;
    private String dingTalkAppSecret;
    private List<FeishuTargetRequest> globalFeishuTargets;
    private List<DingTalkTargetRequest> globalDingTalkTargets;

    public String getDeepseekBaseUrl() {
        return deepseekBaseUrl;
    }

    public void setDeepseekBaseUrl(String deepseekBaseUrl) {
        this.deepseekBaseUrl = deepseekBaseUrl;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    public Boolean getUpdateDeepseekApiKey() {
        return updateDeepseekApiKey;
    }

    public void setUpdateDeepseekApiKey(Boolean updateDeepseekApiKey) {
        this.updateDeepseekApiKey = updateDeepseekApiKey;
    }

    public String getDeepseekApiKey() {
        return deepseekApiKey;
    }

    public void setDeepseekApiKey(String deepseekApiKey) {
        this.deepseekApiKey = deepseekApiKey;
    }

    public Boolean getUpdateDingTalkOpenApiCredentials() {
        return updateDingTalkOpenApiCredentials;
    }

    public void setUpdateDingTalkOpenApiCredentials(Boolean updateDingTalkOpenApiCredentials) {
        this.updateDingTalkOpenApiCredentials = updateDingTalkOpenApiCredentials;
    }

    public String getDingTalkAppKey() {
        return dingTalkAppKey;
    }

    public void setDingTalkAppKey(String dingTalkAppKey) {
        this.dingTalkAppKey = dingTalkAppKey;
    }

    public String getDingTalkAppSecret() {
        return dingTalkAppSecret;
    }

    public void setDingTalkAppSecret(String dingTalkAppSecret) {
        this.dingTalkAppSecret = dingTalkAppSecret;
    }

    public List<FeishuTargetRequest> getGlobalFeishuTargets() {
        return globalFeishuTargets;
    }

    public void setGlobalFeishuTargets(List<FeishuTargetRequest> globalFeishuTargets) {
        this.globalFeishuTargets = globalFeishuTargets;
    }

    public List<DingTalkTargetRequest> getGlobalDingTalkTargets() {
        return globalDingTalkTargets;
    }

    public void setGlobalDingTalkTargets(List<DingTalkTargetRequest> globalDingTalkTargets) {
        this.globalDingTalkTargets = globalDingTalkTargets;
    }
}
