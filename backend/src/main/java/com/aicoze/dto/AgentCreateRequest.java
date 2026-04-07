package com.aicoze.dto;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

import java.util.List;

public class AgentCreateRequest {

    @NotBlank
    @Size(max = 128)
    private String name;

    private String systemPrompt;

    @Size(max = 64)
    private String model;

    private Double temperature;

    private Boolean enableThinking;

    @Size(max = 128)
    private String newsKeyword;

    @Size(max = 128)
    private String newsKeyword2;

    @Size(max = 512)
    private String feishuWebhookUrl;

    @Valid
    private List<FeishuTargetRequest> feishuTargets;

    @Valid
    private List<DingTalkTargetRequest> dingTalkTargets;

    @Valid
    private List<ScheduleSlotRequest> scheduleSlots;

    private Boolean scheduleEnabled;

    @Size(max = 64)
    private String scheduleTimeZone;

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

    public List<FeishuTargetRequest> getFeishuTargets() {
        return feishuTargets;
    }

    public void setFeishuTargets(List<FeishuTargetRequest> feishuTargets) {
        this.feishuTargets = feishuTargets;
    }

    public List<DingTalkTargetRequest> getDingTalkTargets() {
        return dingTalkTargets;
    }

    public void setDingTalkTargets(List<DingTalkTargetRequest> dingTalkTargets) {
        this.dingTalkTargets = dingTalkTargets;
    }

    public Boolean getScheduleEnabled() {
        return scheduleEnabled;
    }

    public void setScheduleEnabled(Boolean scheduleEnabled) {
        this.scheduleEnabled = scheduleEnabled;
    }

    public List<ScheduleSlotRequest> getScheduleSlots() {
        return scheduleSlots;
    }

    public void setScheduleSlots(List<ScheduleSlotRequest> scheduleSlots) {
        this.scheduleSlots = scheduleSlots;
    }

    public String getScheduleTimeZone() {
        return scheduleTimeZone;
    }

    public void setScheduleTimeZone(String scheduleTimeZone) {
        this.scheduleTimeZone = scheduleTimeZone;
    }
}
