package com.sirh.modules.health.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class DailyHealthRemindersSchedulingTest {

    private static final ZoneId PARIS_ZONE = ZoneId.of("Europe/Paris");

    @Test
    void schedulesSameDayWhenBeforeRunTime() {
        // 2026-12-01 02:30 UTC = 03:30 Paris -> next run at 04:00 Paris (03:00 UTC), delay = 30 min
        Instant utcNow = Instant.parse("2026-12-01T02:30:00Z");
        Duration delay = DailyHealthRemindersScheduleCalculator.computeDelayUntilNextRun(utcNow, PARIS_ZONE, 4, 0);
        assertThat(delay).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void schedulesNextDayWhenAtOrAfterRunTime() {
        // 2026-12-01 03:00 UTC = 04:00 Paris -> next run at 2026-12-02 04:00 Paris (24h)
        Instant utcNow = Instant.parse("2026-12-01T03:00:00Z");
        Duration delay = DailyHealthRemindersScheduleCalculator.computeDelayUntilNextRun(utcNow, PARIS_ZONE, 4, 0);
        assertThat(delay).isEqualTo(Duration.ofHours(24));
    }

    @Test
    void handlesSpringForwardDstInvalidLocalTimeSafely() {
        // In Europe/Paris, 2026-03-29 02:00 jumps directly to 03:00 (02:30 does not exist).
        // At 2026-03-29 00:30 UTC (01:30 CET), scheduled local 02:30 must advance past the gap to 03:00 CEST (01:00
        // UTC).
        Instant utcNow = Instant.parse("2026-03-29T00:30:00Z");
        Instant nextRunUtc = DailyHealthRemindersScheduleCalculator.computeNextRunUtc(utcNow, PARIS_ZONE, 2, 30);

        assertThat(nextRunUtc).isEqualTo(Instant.parse("2026-03-29T01:00:00Z"));
        Duration delay = DailyHealthRemindersScheduleCalculator.computeDelayUntilNextRun(utcNow, PARIS_ZONE, 2, 30);
        assertThat(delay).isEqualTo(Duration.ofMinutes(30));
    }
}
