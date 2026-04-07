package com.aicoze.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 定时简报调度：按固定间隔扫描各智能体配置的推送时刻。
 * <ul>
 *   <li>{@code tick-ms >= 60000}：按「时+分」匹配，秒字段可填但仅用于展示或未来扩展。</li>
 *   <li>{@code tick-ms &lt; 60000}（如 1000）：按「时+分+秒」匹配，用于秒级推送时刻。</li>
 * </ul>
 */
@ConfigurationProperties(prefix = "aicoze.scheduler")
public class SchedulerProperties {

    private boolean enabled = false;

    /** 扫描间隔（毫秒），默认每分钟整点触发一次匹配 */
    private long tickMs = 60_000L;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getTickMs() {
        return tickMs;
    }

    public void setTickMs(long tickMs) {
        this.tickMs = tickMs;
    }
}
