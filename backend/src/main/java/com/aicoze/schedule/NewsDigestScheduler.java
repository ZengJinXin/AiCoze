package com.aicoze.schedule;

import com.aicoze.config.SchedulerProperties;
import com.aicoze.entity.AgentConfig;
import com.aicoze.entity.AgentScheduleSlot;
import com.aicoze.repository.AgentConfigRepository;
import com.aicoze.service.AgentConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@ConditionalOnProperty(name = "aicoze.scheduler.enabled", havingValue = "true")
public class NewsDigestScheduler {

    private static final Logger log = LoggerFactory.getLogger(NewsDigestScheduler.class);

    private static final LocalTime LEGACY_DEFAULT_TIME = LocalTime.of(10, 0, 0);

    private final AgentConfigRepository repository;
    private final AgentConfigService agentConfigService;
    private final SchedulerProperties schedulerProperties;

    public NewsDigestScheduler(
            AgentConfigRepository repository,
            AgentConfigService agentConfigService,
            SchedulerProperties schedulerProperties
    ) {
        this.repository = repository;
        this.agentConfigService = agentConfigService;
        this.schedulerProperties = schedulerProperties;
    }

    /**
     * 按 {@link SchedulerProperties#getTickMs()} 周期扫描；与配置时刻对齐后触发简报推送。
     */
    @Scheduled(fixedRateString = "${aicoze.scheduler.tick-ms:60000}")
    public void runScheduledDigest() {
        long tickMs = schedulerProperties.getTickMs();
        if (tickMs < 1L) {
            tickMs = 60_000L;
        }
        List<AgentConfig> agents = repository.findByScheduleEnabledIsTrue();
        for (AgentConfig a : agents) {
            try {
                ZoneId zone = resolveZone(a);
                LocalTime now = LocalTime.now(zone);
                Set<LocalTime> dedupe = new HashSet<LocalTime>();
                boolean anySlot = false;
                if (a.getScheduleSlots() != null) {
                    for (AgentScheduleSlot s : a.getScheduleSlots()) {
                        if (Boolean.FALSE.equals(s.getEnabled()) || s.getTimeOfDay() == null) {
                            continue;
                        }
                        anySlot = true;
                        tryFireDigest(a, now, s.getTimeOfDay(), tickMs, dedupe);
                    }
                }
                if (!anySlot) {
                    tryFireDigest(a, now, LEGACY_DEFAULT_TIME, tickMs, dedupe);
                }
            } catch (Exception ex) {
                log.warn("定时新闻简报失败 agentId={} name={} err={}", a.getId(), a.getName(), ex.getMessage());
            }
        }
    }

    private static ZoneId resolveZone(AgentConfig a) {
        String tz = a.getScheduleTimeZone();
        if (tz == null || tz.trim().isEmpty()) {
            return ZoneId.of("Asia/Shanghai");
        }
        try {
            return ZoneId.of(tz.trim());
        } catch (DateTimeException ex) {
            log.warn("智能体时区无效，改用 Asia/Shanghai agentId={} tz={}", a.getId(), tz);
            return ZoneId.of("Asia/Shanghai");
        }
    }

    private void tryFireDigest(AgentConfig a, LocalTime now, LocalTime slot, long tickMs, Set<LocalTime> dedupe) {
        if (!ScheduleMatchUtils.timeMatches(now, slot, tickMs)) {
            return;
        }
        LocalTime key = ScheduleMatchUtils.dedupeKey(slot, tickMs);
        if (!dedupe.add(key)) {
            return;
        }
        agentConfigService.newsDigest(a.getId(), null, true);
        log.info("定时新闻简报已推送 agentId={} name={} slot={}", a.getId(), a.getName(), slot);
    }
}
