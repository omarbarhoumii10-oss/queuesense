package com.queuesense.prediction;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import com.queuesense.domain.ReportSource;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.service.PlaceNotFoundException;
import com.queuesense.web.dto.ForecastResponse;
import com.queuesense.web.dto.ForecastResponse.HourForecast;
import com.queuesense.web.dto.WeeklyPatternResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.queuesense.domain.OccupancyLevel.BUSY;
import static com.queuesense.domain.OccupancyLevel.EMPTY;
import static com.queuesense.domain.OccupancyLevel.LOW;
import static com.queuesense.domain.OccupancyLevel.MODERATE;
import static com.queuesense.domain.OccupancyLevel.PACKED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PredictionServiceTest {

    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    /** "Now" in every test: Monday 21 December 2026, 08:30 in Tunis (UTC+1). */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);
    private static final Instant NOW = TODAY.atTime(8, 30).atZone(TUNIS).toInstant();
    private static final Long PLACE_ID = 1L;

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private QueueReportRepository reportRepository;

    private PredictionService service;
    private final List<OccupancySample> history = new ArrayList<>();

    @BeforeEach
    void setUp() {
        PredictionProperties properties = new PredictionProperties(TUNIS, 8, 14, 8, 3);
        service = new PredictionService(placeRepository, reportRepository, properties,
                Clock.fixed(NOW, TUNIS));
    }

    /** Adds {@code count} reports on the Monday {@code weeksAgo} weeks before today, at {@code hour}. */
    private void mondayReports(int weeksAgo, int hour, OccupancyLevel level, int count) {
        for (int i = 0; i < count; i++) {
            Instant at = TODAY.minusWeeks(weeksAgo).atTime(hour, 10 + i).atZone(TUNIS).toInstant();
            history.add(new OccupancySample(at, level));
        }
    }

    private void givenHistory() {
        when(placeRepository.existsById(PLACE_ID)).thenReturn(true);
        when(reportRepository.findSamplesSince(eq(PLACE_ID), any())).thenReturn(history);
    }

    /** 4 past Mondays, 2 reports per hour: 8h MODERATE, 9h BUSY, 10h PACKED, 11h LOW. */
    private void typicalMondayMornings() {
        for (int week = 1; week <= 4; week++) {
            mondayReports(week, 8, MODERATE, 2);
            mondayReports(week, 9, BUSY, 2);
            mondayReports(week, 10, PACKED, 2);
            mondayReports(week, 11, LOW, 2);
        }
    }

    // ---- typical level per (weekday, hour) ----

    @Test
    void predictsTheTypicalLevelOfEachHour() {
        typicalMondayMornings();
        givenHistory();

        List<HourForecast> forecast = service.forecast(PLACE_ID).forecast();

        assertThat(forecast).hasSize(8);
        assertThat(forecast.get(0).start()).isEqualTo(OffsetDateTime.parse("2026-12-21T08:00+01:00"));
        assertThat(forecast).extracting(HourForecast::predictedLevel)
                .startsWith(MODERATE, BUSY, PACKED, LOW);
        assertThat(forecast.get(1).score()).isEqualTo(3.0);
        assertThat(forecast.get(1).reportCount()).isEqualTo(8);
    }

    @Test
    void recentReportsWeighMoreThanOldOnes() {
        // Unweighted average would be (1 + 4) / 2 = 2.5 -> BUSY.
        // The place got calmer recently: the recent LOW reports must win.
        mondayReports(1, 9, LOW, 2);
        mondayReports(2, 9, LOW, 2);
        mondayReports(6, 9, PACKED, 2);
        mondayReports(7, 9, PACKED, 2);
        givenHistory();

        HourForecast nineOClock = service.forecast(PLACE_ID).forecast().get(1);

        assertThat(nineOClock.predictedLevel()).isEqualTo(LOW);
        assertThat(nineOClock.score()).isLessThan(2.0);
    }

    @Test
    void onlyLooksAtTheConfiguredHistoryWindow() {
        givenHistory();

        service.forecast(PLACE_ID);

        verify(reportRepository).findSamplesSince(PLACE_ID, NOW.minus(Duration.ofDays(56)));
    }

    // ---- best time to go ----

    @Test
    void bestTimeIsTheCalmestPredictedHour() {
        typicalMondayMornings();
        givenHistory();

        ForecastResponse.BestTime best = service.forecast(PLACE_ID).bestTime();

        assertThat(best.start()).isEqualTo(OffsetDateTime.parse("2026-12-21T11:00+01:00"));
        assertThat(best.predictedLevel()).isEqualTo(LOW);
    }

    @Test
    void bestTimeIgnoresHoursWithoutData() {
        // Only 9h is known. 12h-15h have no data: they must not be picked as "calm".
        for (int week = 1; week <= 3; week++) {
            mondayReports(week, 9, BUSY, 1);
        }
        givenHistory();

        ForecastResponse.BestTime best = service.forecast(PLACE_ID).bestTime();

        assertThat(best.start().getHour()).isEqualTo(9);
        assertThat(best.predictedLevel()).isEqualTo(BUSY);
    }

    @Test
    void onATieTheEarliestHourWins() {
        for (int week = 1; week <= 3; week++) {
            mondayReports(week, 10, EMPTY, 1);
            mondayReports(week, 12, EMPTY, 1);
        }
        givenHistory();

        assertThat(service.forecast(PLACE_ID).bestTime().start().getHour()).isEqualTo(10);
    }

    // ---- confidence and "not enough data" ----

    @Test
    void placeWithoutReportsGetsNoPredictionAtAll() {
        givenHistory();

        ForecastResponse response = service.forecast(PLACE_ID);

        assertThat(response.forecast()).allSatisfy(hour -> {
            assertThat(hour.predictedLevel()).isNull();
            assertThat(hour.score()).isNull();
            assertThat(hour.confidence()).isEqualTo(Confidence.NONE);
        });
        assertThat(response.bestTime()).isNull();
        assertThat(response.observed()).isNull();
        assertThat(response.historyConfidence()).isEqualTo(Confidence.NONE);
        assertThat(response.message()).isEqualTo("Not enough reports yet to predict this place.");
    }

    @Test
    void tooFewReportsInASlotGiveNoValue() {
        mondayReports(1, 8, BUSY, 1);
        mondayReports(2, 8, BUSY, 1);
        givenHistory();

        HourForecast eightOClock = service.forecast(PLACE_ID).forecast().get(0);

        assertThat(eightOClock.predictedLevel()).isNull();
        assertThat(eightOClock.confidence()).isEqualTo(Confidence.NONE);
        assertThat(eightOClock.reportCount()).isEqualTo(2);
    }

    @Test
    void manyReportsOnASingleDayAreNotEnough() {
        // 10 reports from the same Monday describe one morning, not a habit
        mondayReports(1, 8, PACKED, 10);
        givenHistory();

        assertThat(service.forecast(PLACE_ID).forecast().get(0).confidence()).isEqualTo(Confidence.NONE);
    }

    @Test
    void confidenceGrowsWithReportsAndDays() {
        for (int week = 1; week <= 2; week++) {
            mondayReports(week, 8, LOW, 2);           // 4 reports, 2 days   -> LOW
        }
        for (int week = 1; week <= 4; week++) {
            mondayReports(week, 9, LOW, 2);           // 8 reports, 4 days   -> MEDIUM
        }
        for (int week = 1; week <= 6; week++) {
            mondayReports(week, 10, LOW, 4);          // 24 reports, 6 days  -> HIGH
        }
        givenHistory();

        assertThat(service.forecast(PLACE_ID).forecast()).extracting(HourForecast::confidence)
                .startsWith(Confidence.LOW, Confidence.MEDIUM, Confidence.HIGH);
    }

    @Test
    void explainsWhenNoUpcomingHourCanBePredicted() {
        // History exists, but only for Monday evenings: nothing in 8h-15h
        for (int week = 1; week <= 4; week++) {
            mondayReports(week, 18, BUSY, 2);
        }
        givenHistory();

        ForecastResponse response = service.forecast(PLACE_ID);

        assertThat(response.bestTime()).isNull();
        assertThat(response.historyConfidence()).isEqualTo(Confidence.LOW);
        assertThat(response.message()).startsWith("No prediction for the next 8 hours");
    }

    // ---- observed vs predicted ----

    @Test
    void observedIsTheLatestRealReportAndStaysSeparate() {
        typicalMondayMornings();
        givenHistory();
        Place place = new Place("Pharmacie du Centre", PlaceType.PHARMACY, 36.8, 10.18, null);
        QueueReport latest = new QueueReport(place, EMPTY, NOW.minus(Duration.ofMinutes(20)), ReportSource.USER);
        when(reportRepository.findFirstByPlaceIdAndSourceOrderByCreatedAtDesc(PLACE_ID, ReportSource.USER))
                .thenReturn(Optional.of(latest));

        ForecastResponse response = service.forecast(PLACE_ID);

        assertThat(response.observed().occupancyLevel()).isEqualTo(EMPTY);
        assertThat(response.observed().minutesAgo()).isEqualTo(20);
        // The live report does not overwrite the prediction for the current hour
        assertThat(response.forecast().get(0).predictedLevel()).isEqualTo(MODERATE);
        assertThat(response.disclaimer()).contains("not live measurements");
    }

    @Test
    void unknownPlaceThrows() {
        when(placeRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.forecast(99L)).isInstanceOf(PlaceNotFoundException.class);
        assertThatThrownBy(() -> service.weeklyPatterns(99L)).isInstanceOf(PlaceNotFoundException.class);
    }

    // ---- weekly patterns ----

    @Test
    void weeklyPatternsCoverTheWholeWeek() {
        typicalMondayMornings();
        givenHistory();

        WeeklyPatternResponse patterns = service.weeklyPatterns(PLACE_ID);

        assertThat(patterns.days()).hasSize(7);
        assertThat(patterns.days()).allSatisfy(day -> assertThat(day.hours()).hasSize(24));

        WeeklyPatternResponse.DayPattern monday = patterns.days().get(0);
        assertThat(monday.day()).isEqualTo(DayOfWeek.MONDAY);
        assertThat(monday.hours().get(10).typicalLevel()).isEqualTo(PACKED);

        WeeklyPatternResponse.HourPattern sundayTen = patterns.days().get(6).hours().get(10);
        assertThat(sundayTen.typicalLevel()).isNull();
        assertThat(sundayTen.confidence()).isEqualTo(Confidence.NONE);
    }

    @Test
    void scoreIsRoundedToTheNearestLevel() {
        assertThat(PredictionService.toLevel(0.4)).isEqualTo(EMPTY);
        assertThat(PredictionService.toLevel(1.4)).isEqualTo(LOW);
        assertThat(PredictionService.toLevel(1.6)).isEqualTo(MODERATE);
        assertThat(PredictionService.toLevel(3.9)).isEqualTo(PACKED);
    }
}
