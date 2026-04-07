package com.aicoze.entity;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.OneToMany;
import javax.persistence.OrderBy;
import javax.persistence.PrePersist;
import javax.persistence.PreUpdate;
import javax.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "agent_config")
public class AgentConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String name;

    @Column(name = "system_prompt", columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(nullable = false, length = 64)
    private String model = "deepseek-chat";

    @Column(nullable = false)
    private Double temperature = 0.7D;

    @Column(name = "enable_thinking", nullable = false)
    private Boolean enableThinking = Boolean.FALSE;

    /** 对标 Coze 开始节点 keyword（领域一） */
    @Column(name = "news_keyword", length = 128)
    private String newsKeyword;

    /** 对标 Coze 开始节点 keyword2（领域二） */
    @Column(name = "news_keyword2", length = 128)
    private String newsKeyword2;

    /** 飞书机器人 Webhook，后续用于定时推送 */
    @Column(name = "feishu_webhook_url", length = 512)
    private String feishuWebhookUrl;

    /** 是否参与每日定时简报并推送飞书（需同时配置 Webhook） */
    @Column(name = "schedule_enabled", nullable = false)
    private Boolean scheduleEnabled = Boolean.FALSE;

    /** 定时推送所用时区（如 Asia/Shanghai） */
    @Column(name = "schedule_time_zone", nullable = false, length = 64)
    private String scheduleTimeZone = "Asia/Shanghai";

    @BatchSize(size = 32)
    @OneToMany(mappedBy = "agent", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<AgentFeishuTarget> feishuTargets = new ArrayList<AgentFeishuTarget>();

    @BatchSize(size = 32)
    @OneToMany(mappedBy = "agent", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<AgentDingTalkTarget> dingTalkTargets = new ArrayList<AgentDingTalkTarget>();

    @BatchSize(size = 32)
    @OneToMany(mappedBy = "agent", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<AgentScheduleSlot> scheduleSlots = new ArrayList<AgentScheduleSlot>();

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (model == null) {
            model = "deepseek-chat";
        }
        if (scheduleEnabled == null) {
            scheduleEnabled = Boolean.FALSE;
        }
        if (scheduleTimeZone == null || scheduleTimeZone.trim().isEmpty()) {
            scheduleTimeZone = "Asia/Shanghai";
        }
        if (temperature == null) {
            temperature = 0.7D;
        }
        if (enableThinking == null) {
            enableThinking = Boolean.FALSE;
        }
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Boolean getEnableThinking() {
        return enableThinking;
    }

    public void setEnableThinking(Boolean enableThinking) {
        this.enableThinking = enableThinking;
    }

    public String getNewsKeyword() {
        return newsKeyword;
    }

    public void setNewsKeyword(String newsKeyword) {
        this.newsKeyword = newsKeyword;
    }

    public String getNewsKeyword2() {
        return newsKeyword2;
    }

    public void setNewsKeyword2(String newsKeyword2) {
        this.newsKeyword2 = newsKeyword2;
    }

    public String getFeishuWebhookUrl() {
        return feishuWebhookUrl;
    }

    public void setFeishuWebhookUrl(String feishuWebhookUrl) {
        this.feishuWebhookUrl = feishuWebhookUrl;
    }

    public Boolean getScheduleEnabled() {
        return scheduleEnabled;
    }

    public void setScheduleEnabled(Boolean scheduleEnabled) {
        this.scheduleEnabled = scheduleEnabled;
    }

    public String getScheduleTimeZone() {
        return scheduleTimeZone;
    }

    public void setScheduleTimeZone(String scheduleTimeZone) {
        this.scheduleTimeZone = scheduleTimeZone;
    }

    public List<AgentFeishuTarget> getFeishuTargets() {
        return feishuTargets;
    }

    public void setFeishuTargets(List<AgentFeishuTarget> feishuTargets) {
        this.feishuTargets = feishuTargets;
    }

    public List<AgentDingTalkTarget> getDingTalkTargets() {
        return dingTalkTargets;
    }

    public void setDingTalkTargets(List<AgentDingTalkTarget> dingTalkTargets) {
        this.dingTalkTargets = dingTalkTargets;
    }

    public List<AgentScheduleSlot> getScheduleSlots() {
        return scheduleSlots;
    }

    public void setScheduleSlots(List<AgentScheduleSlot> scheduleSlots) {
        this.scheduleSlots = scheduleSlots;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
