package com.queuesense.prediction;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.ReportSource;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.service.PlaceNotFoundException;
import com.queuesense.web.dto.ForecastResponse;
import com.queuesense.web.dto.WeeklyPatternResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Baseline prediction: "how crowded is this place usually, on this weekday, at this hour?"
 * <p>
 * Past reports are grouped by (weekday, hour) in the place's time zone. Each group gives a
 * weighted average of the levels (EMPTY=0 ... PACKED=4), recent reports counting more.
 * The forecast for "next Tuesday 10h" is the average of past Tuesdays at 10h.
 * When a slot has too few reports, no value is given (confidence NONE).
 */
@Service
@Transactional(readOnly = true)
public class PredictionService {

    static final String METHOD = "weekly-profile-v1";
    static final String DISCLAIMER =
            "Predicted values are estimates based on past reports, not live measurements.";

    private final PlaceRepository placeRepository;
    private final QueueReportRepository reportRepository;
    private final PredictionProperties properties;
    private final Clock clock;

    public PredictionService(PlaceRepository placeRepository, QueueReportRepository reportRepository,
                             PredictionProperties properties, Clock clock) {
        this.placeRepository = placeRepository;
        this.reportRepository = reportRepository;
        this.properties = properties;
        this.clock = clock;
    }

    public ForecastResponse forecast(Long placeId) {
        requirePlace(placeId);
        Instant now = clock.instant();
        WeeklyProfile profile = loadProfile(placeId, now);

        ZonedDateTime currentHour = now.atZone(properties.zoneId()).truncatedTo(ChronoUnit.HOURS);
        List<ForecastResponse.HourForecast> hours = new ArrayList<>();
        for (int i = 0; i < properties.horizonHours(); i++) {
            hours.add(predictHour(profile, currentHour.plusHours(i)));
        }

        ForecastResponse.BestTime best = bestTime(hours);
        ForecastResponse.Observed observed = reportRepository
                .findFirstByPlaceIdAndSourceOrderByCreatedAtDesc(placeId, ReportSource.USER)
                .map(r -> new ForecastResponse.Observed(r.getOccupancyLevel(), r.getCreatedAt(),
                        Duration.between(r.getCreatedAt(), now).toMinutes()))
                .orElse(null);

        Confidence historyConfidence = profile.historyConfidence();
        return new ForecastResponse(
                placeId, now, properties.zoneId().getId(), METHOD, DISCLAIMER,
                observed, hours, best, historyConfidence, profile.totalReports(),
                message(historyConfidence, best));
    }

    public WeeklyPatternResponse weeklyPatterns(Long placeId) {
        requirePlace(placeId);
        WeeklyProfile profile = loadProfile(placeId, clock.instant());

        List<WeeklyPatternResponse.DayPattern> days = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            List<WeeklyPatternResponse.HourPattern> hours = new ArrayList<>();
            for (int hour = 0; hour < 24; hour++) {
                WeeklyProfile.Slot slot = profile.slot(day, hour);
                Confidence confidence = profile.confidence(slot);
                boolean known = confidence != Confidence.NONE;
                hours.add(new WeeklyPatternResponse.HourPattern(hour,
                        known ? toLevel(slot.score()) : null,
                        known ? round(slot.score()) : null,
                        confidence, slot.count()));
            }
            days.add(new WeeklyPatternResponse.DayPattern(day, hours));
        }
        return new WeeklyPatternResponse(placeId, properties.zoneId().getId(), METHOD,
                profile.historyConfidence(), profile.totalReports(), days);
    }

    private void requirePlace(Long placeId) {
        if (!placeRepository.existsById(placeId)) {
            throw new PlaceNotFoundException(placeId);
        }
    }

    private WeeklyProfile loadProfile(Long placeId, Instant now) {
        Instant since = now.minus(Duration.ofDays(7L * properties.historyWeeks()));
        List<OccupancySample> samples = reportRepository.findSamplesSince(placeId, since);
        return WeeklyProfile.build(samples, now, properties.zoneId(),
                properties.halfLifeDays(), properties.minReportsPerSlot());
    }

    private ForecastResponse.HourForecast predictHour(WeeklyProfile profile, ZonedDateTime start) {
        WeeklyProfile.Slot slot = profile.slot(start.getDayOfWeek(), start.getHour());
        Confidence confidence = profile.confidence(slot);
        if (confidence == Confidence.NONE) {
            return new ForecastResponse.HourForecast(start.toOffsetDateTime(), null, null,
                    Confidence.NONE, slot.count());
        }
        return new ForecastResponse.HourForecast(start.toOffsetDateTime(), toLevel(slot.score()),
                round(slot.score()), confidence, slot.count());
    }

    /** The calmest hour that has a prediction. On a tie, the earliest wins. */
    private static ForecastResponse.BestTime bestTime(List<ForecastResponse.HourForecast> hours) {
        ForecastResponse.HourForecast best = null;
        for (ForecastResponse.HourForecast hour : hours) {
            if (hour.score() != null && (best == null || hour.score() < best.score())) {
                best = hour;
            }
        }
        return best == null ? null
                : new ForecastResponse.BestTime(best.start(), best.predictedLevel(), best.score(), best.confidence());
    }

    private String message(Confidence historyConfidence, ForecastResponse.BestTime best) {
        if (historyConfidence == Confidence.NONE) {
            return "Not enough reports yet to predict this place.";
        }
        if (best == null) {
            return "No prediction for the next " + properties.horizonHours()
                    + " hours: not enough reports for these time slots (the place may usually be closed).";
        }
        return null;
    }

    /** Rounds to the nearest level: 1.4 -> LOW (1), 1.6 -> MODERATE (2). */
    static OccupancyLevel toLevel(double score) {
        int index = (int) Math.round(score);
        return OccupancyLevel.values()[Math.max(0, Math.min(4, index))];
    }

    private static double round(double score) {
        return Math.round(score * 10) / 10.0;
    }
}
