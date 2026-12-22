package com.queuesense.web.dto;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.prediction.Confidence;

import java.time.DayOfWeek;
import java.util.List;

/**
 * The typical week of a place, 7 days x 24 hours, built from past reports.
 * Meant for a business dashboard (heatmap of busy hours).
 */
public record WeeklyPatternResponse(
        Long placeId,
        String timezone,
        String method,
        Confidence historyConfidence,
        int historyReportCount,
        List<DayPattern> days
) {

    public record DayPattern(DayOfWeek day, List<HourPattern> hours) {
    }

    /** typicalLevel and score are null when confidence is NONE. */
    public record HourPattern(int hour, OccupancyLevel typicalLevel, Double score, Confidence confidence,
                              int reportCount) {
    }
}
