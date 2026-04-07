package com.aicoze.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 返回给前端的系统配置（不含完整 API Key）。
 */
public class AppSettingsResponseDto {

    private String deepseekBaseUrl;
    private String defaultModel;
    private boolean deepseekApiKeyConfigured;
    /** 已配置时展示尾部若干字符，便于辨认 */
    private String deepseekApiKeyHint;
    private boolean dingTalkOpenApiConfigured;
    private String dingTalkAppKeyHint;
    private String dingTalkAppSecretHint;
    /** 系统级飞书 Webhook，存表 global_feishu_target */
    private List<FeishuTargetDto> globalFeishuTargets = new ArrayList<FeishuTargetDto>();
    /** 系统级钉钉目标，存表 global_dingtalk_target */
    private List<DingTalkTargetDto> globalDingTalkTargets = new ArrayList<DingTalkTargetDto>();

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

    public boolean isDeepseekApiKeyConfigured() {
        return deepseekApiKeyConfigured;
    }

    public void setDeepseekApiKeyConfigured(boolean deepseekApiKeyConfigured) {
        this.deepseekApiKeyConfigured = deepseekApiKeyConfigured;
    }

    public String getDeepseekApiKeyHint() {
        return deepseekApiKeyHint;
    }

    public void setDeepseekApiKeyHint(String deepseekApiKeyHint) {
        this.deepseekApiKeyHint = deepseekApiKeyHint;
    }

    public boolean isDingTalkOpenApiConfigured() {
        return dingTalkOpenApiConfigured;
    }

    public void setDingTalkOpenApiConfigured(boolean dingTalkOpenApiConfigured) {
        this.dingTalkOpenApiConfigured = dingTalkOpenApiConfigured;
    }

    public String getDingTalkAppKeyHint() {
        return dingTalkAppKeyHint;
    }

    public void setDingTalkAppKeyHint(String dingTalkAppKeyHint) {
        this.dingTalkAppKeyHint = dingTalkAppKeyHint;
    }

    public String getDingTalkAppSecretHint() {
        return dingTalkAppSecretHint;
    }

    public void setDingTalkAppSecretHint(String dingTalkAppSecretHint) {
        this.dingTalkAppSecretHint = dingTalkAppSecretHint;
    }

    public List<FeishuTargetDto> getGlobalFeishuTargets() {
        return globalFeishuTargets;
    }

    public void setGlobalFeishuTargets(List<FeishuTargetDto> globalFeishuTargets) {
        this.globalFeishuTargets = globalFeishuTargets != null ? globalFeishuTargets : new ArrayList<FeishuTargetDto>();
    }

    public List<DingTalkTargetDto> getGlobalDingTalkTargets() {
        return globalDingTalkTargets;
    }

    public void setGlobalDingTalkTargets(List<DingTalkTargetDto> globalDingTalkTargets) {
        this.globalDingTalkTargets = globalDingTalkTargets != null ? globalDingTalkTargets : new ArrayList<DingTalkTargetDto>();
    }
}
