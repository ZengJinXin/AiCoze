package com.aicoze.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public class NewsDigestResponse {

    private String digest;
    private JsonNode rawUsage;
    private boolean delivered;
    private int deliveredCount;
    /** US-OBS-01：每条飞书推送结果 */
    private List<FeishuDeliveryResultDto> deliveryResults = new ArrayList<FeishuDeliveryResultDto>();

    public NewsDigestResponse() {
    }

    public NewsDigestResponse(
            String digest,
            JsonNode rawUsage,
            boolean delivered,
            int deliveredCount,
            List<FeishuDeliveryResultDto> deliveryResults
    ) {
        this.digest = digest;
        this.rawUsage = rawUsage;
        this.delivered = delivered;
        this.deliveredCount = deliveredCount;
        if (deliveryResults != null) {
            this.deliveryResults = deliveryResults;
        }
    }

    public String getDigest() {
        return digest;
    }

    public void setDigest(String digest) {
        this.digest = digest;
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
