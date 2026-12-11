package com.sirh.modules.health.application.service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.zone.ZoneOffsetTransition;
import java.time.zone.ZoneRules;

public final class DailyHealthRemindersScheduleCalculator {

    private DailyHealthRemindersScheduleCalculator() {}

    public static Instant computeNextRunUtc(Instant utcNow, ZoneId zoneId, int runAtHourLocal, int runAtMinuteLocal) {
        int clampedHour = Math.clamp(runAtHourLocal, 0, 23);
        int clampedMinute = Math.clamp(runAtMinuteLocal, 0, 59);

        ZonedDateTime localNow = utcNow.atZone(zoneId);
        LocalDateTime scheduledLocal =
                LocalDateTime.of(localNow.toLocalDate(), LocalTime.of(clampedHour, clampedMinute));

        if (!scheduledLocal.isAfter(localNow.toLocalDateTime())) {
            scheduledLocal = scheduledLocal.plusDays(1);
        }

        ZoneRules rules = zoneId.getRules();
        ZoneOffsetTransition transition = rules.getTransition(scheduledLocal);
        while (transition != null && transition.isGap()) {
            // Spring-forward DST invalid local time: advance past the gap so the daily run is never skipped.
            scheduledLocal = transition.getDateTimeAfter();
            transition = rules.getTransition(scheduledLocal);
        }

        return scheduledLocal.atZone(zoneId).toInstant();
    }

    public static Duration computeDelayUntilNextRun(
            Instant utcNow, ZoneId zoneId, int runAtHourLocal, int runAtMinuteLocal) {
        Instant nextRunUtc = computeNextRunUtc(utcNow, zoneId, runAtHourLocal, runAtMinuteLocal);
        Duration delay = Duration.between(utcNow, nextRunUtc);
        return delay.isPositive() ? delay : Duration.ofMinutes(1);
    }
}
