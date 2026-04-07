package com.aicoze.schedule;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleMatchUtilsTest {

    @Test
    void minuteModeMatchesIgnoringSeconds() {
        LocalTime now = LocalTime.of(9, 30, 45);
        LocalTime slot = LocalTime.of(9, 30, 0);
        assertTrue(ScheduleMatchUtils.timeMatches(now, slot, 60_000L));
    }

    @Test
    void minuteModeNoMatchDifferentMinute() {
        LocalTime now = LocalTime.of(9, 31, 0);
        LocalTime slot = LocalTime.of(9, 30, 0);
        assertFalse(ScheduleMatchUtils.timeMatches(now, slot, 60_000L));
    }

    @Test
    void secondModeRequiresSameSecond() {
        LocalTime now = LocalTime.of(9, 30, 45);
        LocalTime slot = LocalTime.of(9, 30, 44);
        assertFalse(ScheduleMatchUtils.timeMatches(now, slot, 1000L));
        assertTrue(ScheduleMatchUtils.timeMatches(now, LocalTime.of(9, 30, 45), 1000L));
    }

    @Test
    void dedupeKeyStripsSecondsInMinuteMode() {
        assertEquals(
                LocalTime.of(8, 0, 0),
                ScheduleMatchUtils.dedupeKey(LocalTime.of(8, 0, 59), 60_000L)
        );
    }

    @Test
    void dedupeKeyKeepsSecondsInSecondMode() {
        assertEquals(
                LocalTime.of(8, 0, 5, 0),
                ScheduleMatchUtils.dedupeKey(LocalTime.of(8, 0, 5, 123_000_000), 1000L)
        );
    }
}
