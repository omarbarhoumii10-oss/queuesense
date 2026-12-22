package com.queuesense.web;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class QueueReportControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private QueueReportRepository reportRepository;

    private Place place;

    @BeforeEach
    void setUp() {
        place = placeRepository.save(new Place("La Poste", PlaceType.POST_OFFICE, 36.82, 10.17, null));
    }

    // ---- POST /api/places/{id}/reports ----

    @Test
    void createsAReport() throws Exception {
        mockMvc.perform(post("/api/places/{id}/reports", place.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"occupancyLevel\": \"PACKED\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.placeId").value(place.getId()))
                .andExpect(jsonPath("$.occupancyLevel").value("PACKED"))
                .andExpect(jsonPath("$.createdAt").value(notNullValue()));

        // The new report becomes the place's current occupancy
        mockMvc.perform(get("/api/places/{id}", place.getId()))
                .andExpect(jsonPath("$.currentOccupancy.occupancyLevel").value("PACKED"));
    }

    @Test
    void reportWithoutLevelIs400() throws Exception {
        mockMvc.perform(post("/api/places/{id}/reports", place.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("occupancyLevel"));
    }

    @Test
    void reportWithUnknownLevelIs400() throws Exception {
        mockMvc.perform(post("/api/places/{id}/reports", place.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"occupancyLevel\": \"CROWDED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reportOnUnknownPlaceIs404() throws Exception {
        mockMvc.perform(post("/api/places/{id}/reports", 999_999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"occupancyLevel\": \"LOW\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Place 999999 not found"));
    }

    // ---- GET /api/places/{id}/reports ----

    @Test
    void returnsTheTenMostRecentReportsNewestFirst() throws Exception {
        Instant now = Instant.parse("2026-12-22T12:00:00Z");
        for (int i = 0; i < 12; i++) {
            reportRepository.save(new QueueReport(place, OccupancyLevel.LOW, now.minus(i, ChronoUnit.MINUTES)));
        }

        mockMvc.perform(get("/api/places/{id}/reports", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].createdAt").value("2026-12-22T12:00:00Z"))
                .andExpect(jsonPath("$[9].createdAt").value("2026-12-22T11:51:00Z"));
    }

    @Test
    void placeWithoutReportsReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/places/{id}/reports", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void reportsOfUnknownPlaceIs404() throws Exception {
        mockMvc.perform(get("/api/places/{id}/reports", 999_999))
                .andExpect(status().isNotFound());
    }
}
