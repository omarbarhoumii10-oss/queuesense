package com.queuesense.web;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import com.queuesense.domain.ReportSource;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PredictionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private QueueReportRepository reportRepository;

    @Autowired
    private Clock clock;

    private Place place;
    private Instant now;

    @BeforeEach
    void setUp() {
        place = placeRepository.save(new Place("Bureau de poste", PlaceType.POST_OFFICE, 36.81, 10.18, null));
        now = clock.instant();
    }

    /** One simulated BUSY report on each of the last 3 weeks, same weekday and hour as now. */
    private void sameSlotHistory() {
        for (int week = 1; week <= 3; week++) {
            reportRepository.save(new QueueReport(place, OccupancyLevel.BUSY,
                    now.minus(Duration.ofDays(7L * week)), ReportSource.SIMULATED));
        }
    }

    @Test
    void forecastPredictsTheCurrentHourFromHistory() throws Exception {
        sameSlotHistory();

        mockMvc.perform(get("/api/places/{id}/forecast", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placeId").value(place.getId()))
                .andExpect(jsonPath("$.timezone").value("Africa/Tunis"))
                .andExpect(jsonPath("$.method").value("weekly-profile-v1"))
                .andExpect(jsonPath("$.disclaimer").value(notNullValue()))
                .andExpect(jsonPath("$.forecast", hasSize(8)))
                .andExpect(jsonPath("$.forecast[0].predictedLevel").value("BUSY"))
                .andExpect(jsonPath("$.forecast[0].score").value(3.0))
                .andExpect(jsonPath("$.forecast[0].confidence").value("LOW"))
                .andExpect(jsonPath("$.forecast[0].reportCount").value(3))
                .andExpect(jsonPath("$.bestTime.predictedLevel").value("BUSY"))
                .andExpect(jsonPath("$.historyReportCount").value(3))
                .andExpect(jsonPath("$.message").value(nullValue()));
    }

    @Test
    void simulatedHistoryIsNeverReturnedAsObserved() throws Exception {
        sameSlotHistory();

        mockMvc.perform(get("/api/places/{id}/forecast", place.getId()))
                .andExpect(jsonPath("$.observed").value(nullValue()));
    }

    @Test
    void observedIsTheLatestRealReport() throws Exception {
        sameSlotHistory();
        // Yesterday: a different (weekday, hour) slot, so it does not change today's prediction.
        // (A real report in the current slot would rightly be part of the history.)
        reportRepository.save(new QueueReport(place, OccupancyLevel.EMPTY, now.minus(Duration.ofDays(1))));

        mockMvc.perform(get("/api/places/{id}/forecast", place.getId()))
                .andExpect(jsonPath("$.observed.occupancyLevel").value("EMPTY"))
                .andExpect(jsonPath("$.observed.minutesAgo").value(1440))
                // Observed and predicted are reported side by side, never merged
                .andExpect(jsonPath("$.forecast[0].predictedLevel").value("BUSY"));
    }

    @Test
    void placeWithoutHistorySaysNotEnoughData() throws Exception {
        mockMvc.perform(get("/api/places/{id}/forecast", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.forecast[*].predictedLevel", everyItem(nullValue())))
                .andExpect(jsonPath("$.forecast[*].confidence", everyItem(org.hamcrest.Matchers.is("NONE"))))
                .andExpect(jsonPath("$.bestTime").value(nullValue()))
                .andExpect(jsonPath("$.historyConfidence").value("NONE"))
                .andExpect(jsonPath("$.message").value("Not enough reports yet to predict this place."));
    }

    @Test
    void patternsReturnTheWholeWeek() throws Exception {
        sameSlotHistory();

        mockMvc.perform(get("/api/places/{id}/patterns", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(7)))
                .andExpect(jsonPath("$.days[0].day").value("MONDAY"))
                .andExpect(jsonPath("$.days[0].hours", hasSize(24)))
                .andExpect(jsonPath("$.historyReportCount").value(3));
    }

    @Test
    void unknownPlaceIs404() throws Exception {
        mockMvc.perform(get("/api/places/{id}/forecast", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Place 999999 not found"));
        mockMvc.perform(get("/api/places/{id}/patterns", 999_999))
                .andExpect(status().isNotFound());
    }
}
