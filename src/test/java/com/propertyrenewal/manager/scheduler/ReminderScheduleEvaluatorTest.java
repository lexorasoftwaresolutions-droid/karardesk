package com.propertyrenewal.manager.scheduler;

import com.propertyrenewal.manager.entity.ReminderSetting;
import com.propertyrenewal.manager.entity.ReminderDaySchedule;
import com.propertyrenewal.manager.enums.SchedulerFrequency;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderScheduleEvaluatorTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final ReminderScheduleEvaluator evaluator = new ReminderScheduleEvaluator();

    /** 2026-10-01 is a Thursday, 2026-10-02 a Friday, 2026-10-05 a Monday. */
    private Instant at(int day, int hour, int minute) {
        return LocalDateTime.of(2026, 10, day, hour, minute).atZone(ZONE).toInstant();
    }

    private ReminderSetting setting(SchedulerFrequency frequency, LocalTime runTime, DayOfWeek runDay, Instant lastRunAt) {
        ReminderSetting setting = new ReminderSetting();
        setting.setSchedulerFrequency(frequency);
        setting.setRunTime(runTime);
        setting.setRunDayOfWeek(runDay);
        setting.setLastRunAt(lastRunAt);
        return setting;
    }

    // ---------- hourly ----------

    @Test
    void hourlyRunsImmediatelyWhenItHasNeverRun() {
        assertThat(evaluator.isDue(setting(SchedulerFrequency.HOURLY, null, null, null), at(1, 10, 0), ZONE)).isTrue();
    }

    @Test
    void hourlyWaitsAFullHourBetweenRuns() {
        Instant lastRun = at(1, 10, 0);
        ReminderSetting hourly = setting(SchedulerFrequency.HOURLY, null, null, lastRun);

        assertThat(evaluator.isDue(hourly, at(1, 10, 59), ZONE)).isFalse();
        assertThat(evaluator.isDue(hourly, at(1, 11, 0), ZONE)).isTrue();
    }

    // ---------- daily ----------

    @Test
    void dailyWaitsForTheConfiguredTime() {
        ReminderSetting daily = setting(SchedulerFrequency.DAILY, LocalTime.of(9, 0), null, null);

        assertThat(evaluator.isDue(daily, at(1, 8, 59), ZONE)).isFalse();
        assertThat(evaluator.isDue(daily, at(1, 9, 0), ZONE)).isTrue();
        assertThat(evaluator.isDue(daily, at(1, 17, 30), ZONE)).isTrue();
    }

    @Test
    void dailyRunsOnlyOncePerDay() {
        ReminderSetting ranToday = setting(SchedulerFrequency.DAILY, LocalTime.of(9, 0), null, at(1, 9, 1));
        ReminderSetting ranYesterday = setting(SchedulerFrequency.DAILY, LocalTime.of(9, 0), null, at(1, 9, 1).minusSeconds(86400));

        assertThat(evaluator.isDue(ranToday, at(1, 12, 0), ZONE)).isFalse();
        assertThat(evaluator.isDue(ranYesterday, at(1, 12, 0), ZONE)).isTrue();
    }

    @Test
    void dailyWithoutARunTimeNeverRuns() {
        assertThat(evaluator.isDue(setting(SchedulerFrequency.DAILY, null, null, null), at(1, 12, 0), ZONE)).isFalse();
    }

    @Test
    void individualReminderDaysRunAtTheirOwnConfiguredTimesOncePerDay() {
        ReminderDaySchedule morning = new ReminderDaySchedule(60, LocalTime.of(9, 0), null);
        ReminderDaySchedule evening = new ReminderDaySchedule(30, LocalTime.of(18, 30), null);

        assertThat(evaluator.isDue(morning, at(1, 8, 59), ZONE)).isFalse();
        assertThat(evaluator.isDue(morning, at(1, 9, 0), ZONE)).isTrue();
        assertThat(evaluator.isDue(evening, at(1, 18, 29), ZONE)).isFalse();
        assertThat(evaluator.isDue(evening, at(1, 18, 30), ZONE)).isTrue();

        morning.setLastRunAt(at(1, 9, 0));
        assertThat(evaluator.isDue(morning, at(1, 12, 0), ZONE)).isFalse();
        assertThat(evaluator.isDue(morning, at(2, 9, 0), ZONE)).isTrue();
    }

    // ---------- weekly ----------

    @Test
    void weeklyRunsOnlyOnTheConfiguredWeekday() {
        ReminderSetting friday = setting(SchedulerFrequency.WEEKLY, LocalTime.of(9, 0), DayOfWeek.FRIDAY, null);

        assertThat(evaluator.isDue(friday, at(1, 10, 0), ZONE)).isFalse();   // Thursday
        assertThat(evaluator.isDue(friday, at(2, 8, 0), ZONE)).isFalse();    // Friday, too early
        assertThat(evaluator.isDue(friday, at(2, 10, 0), ZONE)).isTrue();    // Friday, after 09:00
    }

    @Test
    void weeklyDoesNotRunTwiceOnTheSameDay() {
        ReminderSetting friday = setting(SchedulerFrequency.WEEKLY, LocalTime.of(9, 0), DayOfWeek.FRIDAY, at(2, 9, 5));

        assertThat(evaluator.isDue(friday, at(2, 15, 0), ZONE)).isFalse();
    }

    @Test
    void weeklyWithoutADayFallsBackToMonday() {
        ReminderSetting noDay = setting(SchedulerFrequency.WEEKLY, LocalTime.of(9, 0), null, null);

        assertThat(evaluator.isDue(noDay, at(5, 10, 0), ZONE)).isTrue();     // Monday
        assertThat(evaluator.isDue(noDay, at(2, 10, 0), ZONE)).isFalse();    // Friday
    }
}
