package com.queuesense.simulator;

import com.queuesense.domain.PlaceType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class TrafficPatternsTest {

    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");

    /** Tuesday 15 December 2026 (mid-month) at the given hour. */
    private static ZonedDateTime tuesday(int hour) {
        return LocalDateTime.of(2026, 12, 15, hour, 0).atZone(TUNIS);
    }

    private static double score(PlaceType type, ZonedDateTime time) {
        return TrafficPatterns.expectedScore(type, time).orElseThrow();
    }

    @Test
    void universityRestaurantIsPackedAtNoon() {
        assertThat(score(PlaceType.UNIVERSITY_RESTAURANT, tuesday(12)))
                .isGreaterThan(score(PlaceType.UNIVERSITY_RESTAURANT, tuesday(11)))
                .isGreaterThanOrEqualTo(3.5);
        assertThat(TrafficPatterns.expectedScore(PlaceType.UNIVERSITY_RESTAURANT, tuesday(16))).isEmpty();
    }

    @Test
    void pharmacyPeaksInTheMorningAndAfterWork() {
        double lunch = score(PlaceType.PHARMACY, tuesday(13));
        assertThat(score(PlaceType.PHARMACY, tuesday(9))).isGreaterThan(lunch);
        assertThat(score(PlaceType.PHARMACY, tuesday(18))).isGreaterThan(lunch);
    }

    @Test
    void bankIsBusierAtTheStartOfTheMonth() {
        ZonedDateTime startOfMonth = LocalDateTime.of(2026, 12, 2, 10, 0).atZone(TUNIS); // Wednesday
        ZonedDateTime midMonth = LocalDateTime.of(2026, 12, 16, 10, 0).atZone(TUNIS);    // Wednesday

        assertThat(score(PlaceType.BANK, startOfMonth)).isGreaterThan(score(PlaceType.BANK, midMonth));
    }

    @Test
    void placesAreClosedAtNightAndMostAreClosedOnSunday() {
        ZonedDateTime sunday = LocalDateTime.of(2026, 12, 20, 10, 0).atZone(TUNIS);

        for (PlaceType type : PlaceType.values()) {
            assertThat(TrafficPatterns.expectedScore(type, tuesday(3))).as(type + " at 3am").isEmpty();
        }
        assertThat(TrafficPatterns.expectedScore(PlaceType.BANK, sunday)).isEmpty();
        assertThat(TrafficPatterns.expectedScore(PlaceType.POST_OFFICE, sunday)).isEmpty();
        // Pharmacies stay open on Sunday morning
        assertThat(TrafficPatterns.expectedScore(PlaceType.PHARMACY, sunday)).isPresent();
    }
}
