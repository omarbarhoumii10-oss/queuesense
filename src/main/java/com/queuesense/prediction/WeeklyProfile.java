package com.queuesense.prediction;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The "typical week" of a place: 7 days x 24 hours = 168 time slots.
 * Each slot holds a recency-weighted average of the reports that fell in it.
 */
final class WeeklyProfile {

    private final Slot[][] slots = new Slot[7][24];
    private final Set<LocalDate> daysWithReports = new HashSet<>();
    private final int minReportsPerSlot;
    private int totalReports;

    private WeeklyProfile(int minReportsPerSlot) {
        this.minReportsPerSlot = minReportsPerSlot;
        for (int d = 0; d < 7; d++) {
            for (int h = 0; h < 24; h++) {
                slots[d][h] = new Slot();
            }
        }
    }

    static WeeklyProfile build(List<OccupancySample> samples, Instant now, ZoneId zone,
                               double halfLifeDays, int minReportsPerSlot) {
        WeeklyProfile profile = new WeeklyProfile(minReportsPerSlot);
        for (OccupancySample sample : samples) {
            ZonedDateTime local = sample.createdAt().atZone(zone);
            double ageDays = Math.max(0, Duration.between(sample.createdAt(), now).toMinutes() / 1440.0);
            // Half-life weighting: 1.0 today, 0.5 after halfLifeDays, 0.25 after twice that...
            double weight = Math.pow(0.5, ageDays / halfLifeDays);

            profile.slot(local.getDayOfWeek(), local.getHour())
                    .add(sample.occupancyLevel().ordinal(), weight, local.toLocalDate());
            profile.daysWithReports.add(local.toLocalDate());
            profile.totalReports++;
        }
        return profile;
    }

    Slot slot(DayOfWeek day, int hour) {
        return slots[day.getValue() - 1][hour];
    }

    int totalReports() {
        return totalReports;
    }

    int daysWithReports() {
        return daysWithReports.size();
    }

    /**
     * Trust in one slot. Reports must come from several different days:
     * ten reports on the same afternoon describe one afternoon, not a habit.
     */
    Confidence confidence(Slot slot) {
        int reports = slot.count();
        int days = slot.distinctDays();
        if (reports < minReportsPerSlot || days < 2) {
            return Confidence.NONE;
        }
        if (reports >= 20 && days >= 5) {
            return Confidence.HIGH;
        }
        if (reports >= 8 && days >= 3) {
            return Confidence.MEDIUM;
        }
        return Confidence.LOW;
    }

    /** Trust in the history as a whole: how many different days have reports. */
    Confidence historyConfidence() {
        int days = daysWithReports();
        if (totalReports < minReportsPerSlot || days < 2) {
            return Confidence.NONE;
        }
        if (days >= 21) {
            return Confidence.HIGH;
        }
        if (days >= 7) {
            return Confidence.MEDIUM;
        }
        return Confidence.LOW;
    }

    static final class Slot {
        private double weightedSum;
        private double weightSum;
        private int count;
        private final Set<LocalDate> days = new HashSet<>();

        void add(int levelOrdinal, double weight, LocalDate day) {
            weightedSum += levelOrdinal * weight;
            weightSum += weight;
            count++;
            days.add(day);
        }

        /** Weighted average on the 0 (EMPTY) .. 4 (PACKED) scale. NaN when empty. */
        double score() {
            return weightSum == 0 ? Double.NaN : weightedSum / weightSum;
        }

        int count() {
            return count;
        }

        int distinctDays() {
            return days.size();
        }
    }
}
