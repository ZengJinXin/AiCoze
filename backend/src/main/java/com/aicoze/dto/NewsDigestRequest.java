package com.aicoze.dto;

/**
 * 可选：传入模拟「插件聚合」正文；为空则使用内置占位素材（便于联调）。
 */
public class NewsDigestRequest {

    private String rawSnippets;
    /**
     * 为 true 时向所有已配置的 Webhook 推送（系统级与智能体上的飞书、钉钉目标均包含）。
     * 字段名保留 deliverToFeishu 以兼容旧客户端。
     */
    private Boolean deliverToFeishu;

    public String getRawSnippets() {
        return rawSnippets;
    }

    public void setRawSnippets(String rawSnippets) {
        this.rawSnippets = rawSnippets;
    }

    public Boolean getDeliverToFeishu() {
        return deliverToFeishu;
    }

    public void setDeliverToFeishu(Boolean deliverToFeishu) {
        this.deliverToFeishu = deliverToFeishu;
    }
}
