package com.aicoze.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.Table;

/**
 * 全局系统配置（单条记录 id=1），由前端「系统配置」页维护。
 */
@Entity
@Table(name = "app_global_settings")
public class AppGlobalSettings {

    public static final long SINGLETON_ID = 1L;

    @Id
    @Column(nullable = false)
    private Long id = SINGLETON_ID;

    @Lob
    @Column(name = "deepseek_api_key")
    private String deepseekApiKey;

    @Column(name = "deepseek_base_url", length = 512)
    private String deepseekBaseUrl;

    @Column(name = "default_model", length = 64)
    private String defaultModel;

    /** 钉钉开放平台企业内部应用 Client ID（与机器人发群消息配套） */
    @Column(name = "dingtalk_app_key", length = 256)
    private String dingtalkAppKey;

    @Lob
    @Column(name = "dingtalk_app_secret")
    private String dingtalkAppSecret;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDeepseekApiKey() {
        return deepseekApiKey;
    }

    public void setDeepseekApiKey(String deepseekApiKey) {
        this.deepseekApiKey = deepseekApiKey;
    }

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

    public String getDingtalkAppKey() {
        return dingtalkAppKey;
    }

    public void setDingtalkAppKey(String dingtalkAppKey) {
        this.dingtalkAppKey = dingtalkAppKey;
    }

    public String getDingtalkAppSecret() {
        return dingtalkAppSecret;
    }

    public void setDingtalkAppSecret(String dingtalkAppSecret) {
        this.dingtalkAppSecret = dingtalkAppSecret;
    }
}
