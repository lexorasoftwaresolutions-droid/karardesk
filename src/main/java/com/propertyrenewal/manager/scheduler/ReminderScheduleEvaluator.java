package com.propertyrenewal.manager.scheduler;

import com.propertyrenewal.manager.entity.ReminderDaySchedule;
import com.propertyrenewal.manager.entity.ReminderSetting;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** Decides whether an organization's configured schedule (hourly / daily / weekly) is due at a given moment. */
@Component
public class ReminderScheduleEvaluator {

    public boolean isDue(ReminderDaySchedule schedule, Instant now, ZoneId zone) {
        return isDailyRunDue(schedule.getRunTime(), schedule.getLastRunAt(), now.atZone(zone), zone);
    }

    public boolean isDue(ReminderSetting setting, Instant now, ZoneId zone) {
        Instant lastRunAt = setting.getLastRunAt();
        ZonedDateTime current = now.atZone(zone);

        return switch (setting.getSchedulerFrequency()) {
            case HOURLY -> lastRunAt == null || !now.isBefore(lastRunAt.plus(Duration.ofHours(1)));
            case DAILY -> isDailyRunDue(setting.getRunTime(), lastRunAt, current, zone);
            case WEEKLY -> current.getDayOfWeek() == weekdayOrMonday(setting.getRunDayOfWeek())
                    && isDailyRunDue(setting.getRunTime(), lastRunAt, current, zone);
        };
    }

    private boolean isDailyRunDue(LocalTime runTime, Instant lastRunAt, ZonedDateTime current, ZoneId zone) {
        if (runTime == null || current.toLocalTime().isBefore(runTime)) {
            return false;
        }
        boolean alreadyRanToday = lastRunAt != null && lastRunAt.atZone(zone).toLocalDate().equals(current.toLocalDate());
        return !alreadyRanToday;
    }

    private DayOfWeek weekdayOrMonday(DayOfWeek dayOfWeek) {
        return dayOfWeek == null ? DayOfWeek.MONDAY : dayOfWeek;
    }
}
