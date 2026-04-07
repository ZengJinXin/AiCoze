package com.aicoze.schedule;

import java.time.LocalTime;

/**
 * 将「当前时间」与配置的推送时刻对齐：长间隔按分，短间隔按秒。
 */
public final class ScheduleMatchUtils {

    private static final long MINUTE_MATCH_THRESHOLD_MS = 60_000L;

    private ScheduleMatchUtils() {
    }

    public static boolean timeMatches(LocalTime now, LocalTime slot, long tickMs) {
        LocalTime n = now.withNano(0);
        LocalTime s = slot.withNano(0);
        if (tickMs >= MINUTE_MATCH_THRESHOLD_MS) {
            return n.getHour() == s.getHour() && n.getMinute() == s.getMinute();
        }
        return n.getHour() == s.getHour()
                && n.getMinute() == s.getMinute()
                && n.getSecond() == s.getSecond();
    }

    /** 同一触发窗口内去重（避免重复配置同一时刻推送两次） */
    public static LocalTime dedupeKey(LocalTime slot, long tickMs) {
        LocalTime s = slot.withNano(0);
        if (tickMs >= MINUTE_MATCH_THRESHOLD_MS) {
            return s.withSecond(0);
        }
        return s;
    }
}
