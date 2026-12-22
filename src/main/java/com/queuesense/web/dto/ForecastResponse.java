package com.queuesense.web.dto;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.prediction.Confidence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Forecast for the next hours of a place.
 * "observed" is a real report; everything under "forecast" and "bestTime" is an estimate.
 *
 * @param observed          latest real (user) report, or null if there is none
 * @param forecast          one entry per hour, starting with the current hour
 * @param bestTime          calmest predicted hour in the forecast, or null if nothing can be predicted
 * @param historyConfidence how much history this place has overall
 * @param message           plain-language explanation when data is missing, otherwise null
 */
public record ForecastResponse(
        Long placeId,
        Instant generatedAt,
        String timezone,
        String method,
        String disclaimer,
        Observed observed,
        List<HourForecast> forecast,
        BestTime bestTime,
        Confidence historyConfidence,
        int historyReportCount,
        String message
) {

    /** A real report, as it was made. Never a prediction. */
    public record Observed(OccupancyLevel occupancyLevel, Instant reportedAt, long minutesAgo) {
    }

    /**
     * Prediction for one hour. When confidence is NONE, predictedLevel and score are null:
     * the API does not make up a value.
     *
     * @param score       weighted average on the 0 (EMPTY) .. 4 (PACKED) scale
     * @param reportCount past reports in this weekday + hour slot
     */
    public record HourForecast(
            OffsetDateTime start,
            OccupancyLevel predictedLevel,
            Double score,
            Confidence confidence,
            int reportCount
    ) {
    }

    public record BestTime(OffsetDateTime start, OccupancyLevel predictedLevel, Double score, Confidence confidence) {
    }
}
