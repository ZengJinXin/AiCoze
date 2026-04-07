package com.aicoze.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public class TryChatResponse {

    private String reply;
    private JsonNode rawUsage;
    private boolean delivered;
    private int deliveredCount;
    private List<FeishuDeliveryResultDto> deliveryResults = new ArrayList<FeishuDeliveryResultDto>();

    public TryChatResponse() {
    }

    public TryChatResponse(String reply, JsonNode rawUsage) {
        this(reply, rawUsage, false, 0, new ArrayList<FeishuDeliveryResultDto>());
    }

    public TryChatResponse(
            String reply,
            JsonNode rawUsage,
            boolean delivered,
            int deliveredCount,
            List<FeishuDeliveryResultDto> deliveryResults
    ) {
        this.reply = reply;
        this.rawUsage = rawUsage;
        this.delivered = delivered;
        this.deliveredCount = deliveredCount;
        if (deliveryResults != null) {
            this.deliveryResults = deliveryResults;
        }
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public JsonNode getRawUsage() {
        return rawUsage;
    }

    public void setRawUsage(JsonNode rawUsage) {
        this.rawUsage = rawUsage;
    }

    public boolean isDelivered() {
        return delivered;
    }

    public void setDelivered(boolean delivered) {
        this.delivered = delivered;
    }

    public int getDeliveredCount() {
        return deliveredCount;
    }

    public void setDeliveredCount(int deliveredCount) {
        this.deliveredCount = deliveredCount;
    }

    public List<FeishuDeliveryResultDto> getDeliveryResults() {
        return deliveryResults;
    }

    public void setDeliveryResults(List<FeishuDeliveryResultDto> deliveryResults) {
        this.deliveryResults = deliveryResults != null ? deliveryResults : new ArrayList<FeishuDeliveryResultDto>();
    }
}
