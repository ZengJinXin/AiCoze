package com.aicoze.dto;

import java.util.ArrayList;
import java.util.List;

/** 与简报/试跑实际推送时 collectOutboundEndpoints 一致的目标列表快照 */
public class OutboundPushPreviewResponse {

    private int totalCount;
    private List<OutboundPushTargetItemDto> targets = new ArrayList<OutboundPushTargetItemDto>();

    public int getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(int totalCount) {
        this.totalCount = totalCount;
    }

    public List<OutboundPushTargetItemDto> getTargets() {
        return targets;
    }

    public void setTargets(List<OutboundPushTargetItemDto> targets) {
        this.targets = targets != null ? targets : new ArrayList<OutboundPushTargetItemDto>();
    }
}
