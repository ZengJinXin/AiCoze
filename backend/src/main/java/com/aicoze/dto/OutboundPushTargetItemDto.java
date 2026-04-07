package com.aicoze.dto;

/** 合并全局与本智能体后的单条外发目标（仅预览，不触发网络请求） */
public class OutboundPushTargetItemDto {

    /** feishu | dingtalk */
    private String channel;
    private String targetLabel;
    private String destinationMasked;

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getTargetLabel() {
        return targetLabel;
    }

    public void setTargetLabel(String targetLabel) {
        this.targetLabel = targetLabel;
    }

    public String getDestinationMasked() {
        return destinationMasked;
    }

    public void setDestinationMasked(String destinationMasked) {
        this.destinationMasked = destinationMasked;
    }
}
