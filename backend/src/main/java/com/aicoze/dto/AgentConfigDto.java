package com.aicoze.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentConfigDto {

    private Long id;
    private String name;
    private String systemPrompt;
    private String model;
    private Double temperature;
    private Boolean enableThinking;
    private String newsKeyword;
    private String newsKeyword2;
    /** 多群推送：每个 Webhook 对应飞书文档中「一个群内的一个自定义机器人」 */
    private List<FeishuTargetDto> feishuTargets;
    /** 钉钉：Webhook 或 robotCode + openConversationId */
    private List<DingTalkTargetDto> dingTalkTargets;
    private Boolean scheduleEnabled;
    /** 定时推送时区，如 Asia/Shanghai */
    private String scheduleTimeZone;
    /** 每日多次推送时刻 */
    private List<ScheduleSlotDto> scheduleSlots;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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

    public List<FeishuTargetDto> getFeishuTargets() {
        return feishuTargets;
    }

    public void setFeishuTargets(List<FeishuTargetDto> feishuTargets) {
        this.feishuTargets = feishuTargets;
    }

    public List<DingTalkTargetDto> getDingTalkTargets() {
        return dingTalkTargets;
    }

    public void setDingTalkTargets(List<DingTalkTargetDto> dingTalkTargets) {
        this.dingTalkTargets = dingTalkTargets;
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

    public List<ScheduleSlotDto> getScheduleSlots() {
        return scheduleSlots;
    }

    public void setScheduleSlots(List<ScheduleSlotDto> scheduleSlots) {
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
