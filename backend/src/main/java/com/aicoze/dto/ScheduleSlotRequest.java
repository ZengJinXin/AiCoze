package com.aicoze.dto;

/**
 * 创建/更新智能体时的定时推送时刻行；空 {@code timeOfDay} 的行会被忽略。
 */
public class ScheduleSlotRequest {

    private String timeOfDay;
    private Boolean enabled;
    private Integer sortOrder;

    public String getTimeOfDay() {
        return timeOfDay;
    }

    public void setTimeOfDay(String timeOfDay) {
        this.timeOfDay = timeOfDay;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
