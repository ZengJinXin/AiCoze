package com.aicoze.dto;

import javax.validation.constraints.NotBlank;

public class TryChatRequest {

    @NotBlank
    private String userMessage;

    /**
     * 与简报接口一致：为 true 时按智能体与全局配置，向飞书/钉钉全部已启用目标推送模型回复。
     */
    private Boolean deliverToFeishu;

    public String getUserMessage() {
        return userMessage;
    }

    public void setUserMessage(String userMessage) {
        this.userMessage = userMessage;
    }

    public Boolean getDeliverToFeishu() {
        return deliverToFeishu;
    }

    public void setDeliverToFeishu(Boolean deliverToFeishu) {
        this.deliverToFeishu = deliverToFeishu;
    }
}
