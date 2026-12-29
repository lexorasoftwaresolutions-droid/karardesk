package com.propertyrenewal.manager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;
import java.time.LocalTime;

@Embeddable
public class ReminderDaySchedule {

    @Column(name = "days_before_expiry", nullable = false)
    private int daysBeforeExpiry;

    @Column(name = "run_time", nullable = false)
    private LocalTime runTime;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    public ReminderDaySchedule() {
    }

    public ReminderDaySchedule(int daysBeforeExpiry, LocalTime runTime, Instant lastRunAt) {
        this.daysBeforeExpiry = daysBeforeExpiry;
        this.runTime = runTime;
        this.lastRunAt = lastRunAt;
    }

    public int getDaysBeforeExpiry() { return daysBeforeExpiry; }
    public void setDaysBeforeExpiry(int daysBeforeExpiry) { this.daysBeforeExpiry = daysBeforeExpiry; }
    public LocalTime getRunTime() { return runTime; }
    public void setRunTime(LocalTime runTime) { this.runTime = runTime; }
    public Instant getLastRunAt() { return lastRunAt; }
    public void setLastRunAt(Instant lastRunAt) { this.lastRunAt = lastRunAt; }
}
