package com.aicoze.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class FeishuTargetRequest {

    @Size(max = 128)
    private String displayName;

    @NotBlank
    @Size(max = 512)
    private String webhookUrl;

    private Boolean enabled;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getWebhookUrl() {
        return webhookUrl;
    }

    public void setWebhookUrl(String webhookUrl) {
        this.webhookUrl = webhookUrl;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
