package com.queuesense.web;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import com.queuesense.domain.ReportSource;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full stack: HTTP request -> controller -> service -> repository -> H2.
 * Each test runs in a transaction that is rolled back at the end.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlaceControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private QueueReportRepository reportRepository;

    private Place savePlace(String name, PlaceType type) {
        return placeRepository.save(new Place(name, type, 36.80, 10.18, null));
    }

    // ---- GET /api/places ----

    @Test
    void listsAllPlaces() throws Exception {
        savePlace("Pharmacie Centrale", PlaceType.PHARMACY);
        savePlace("La Poste", PlaceType.POST_OFFICE);

        mockMvc.perform(get("/api/places"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void filtersByTypeAndSearch() throws Exception {
        savePlace("Pharmacie Centrale", PlaceType.PHARMACY);
        savePlace("Pharmacie du Lac", PlaceType.PHARMACY);
        savePlace("Banque Centrale", PlaceType.BANK);

        mockMvc.perform(get("/api/places").param("type", "PHARMACY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/places").param("type", "PHARMACY").param("search", "centrale"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Pharmacie Centrale"));
    }

    @Test
    void unknownTypeFilterIs400() throws Exception {
        mockMvc.perform(get("/api/places").param("type", "CINEMA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid value 'CINEMA' for parameter 'type'"));
    }

    // ---- GET /api/places/{id} ----

    @Test
    void getPlaceReturnsItsCurrentOccupancy() throws Exception {
        Place place = savePlace("Pharmacie Centrale", PlaceType.PHARMACY);
        reportRepository.save(new QueueReport(place, OccupancyLevel.LOW, Instant.parse("2026-12-22T08:00:00Z")));
        reportRepository.save(new QueueReport(place, OccupancyLevel.BUSY, Instant.parse("2026-12-22T09:00:00Z")));

        mockMvc.perform(get("/api/places/{id}", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(place.getId()))
                .andExpect(jsonPath("$.name").value("Pharmacie Centrale"))
                .andExpect(jsonPath("$.type").value("PHARMACY"))
                .andExpect(jsonPath("$.currentOccupancy.occupancyLevel").value("BUSY"))
                .andExpect(jsonPath("$.currentOccupancy.createdAt").value("2026-12-22T09:00:00Z"));
    }

    @Test
    void simulatedReportsAreNeverShownAsCurrentOccupancy() throws Exception {
        Place place = savePlace("Pharmacie Centrale", PlaceType.PHARMACY);
        reportRepository.save(new QueueReport(place, OccupancyLevel.LOW, Instant.parse("2026-12-22T08:00:00Z")));
        reportRepository.save(new QueueReport(place, OccupancyLevel.PACKED, Instant.parse("2026-12-22T09:00:00Z"),
                ReportSource.SIMULATED));

        mockMvc.perform(get("/api/places/{id}", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentOccupancy.occupancyLevel").value("LOW"))
                .andExpect(jsonPath("$.currentOccupancy.source").value("USER"));
    }

    @Test
    void getPlaceWithoutReportsHasNullOccupancy() throws Exception {
        Place place = savePlace("La Poste", PlaceType.POST_OFFICE);

        mockMvc.perform(get("/api/places/{id}", place.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentOccupancy").value(nullValue()));
    }

    @Test
    void unknownPlaceIs404() throws Exception {
        mockMvc.perform(get("/api/places/{id}", 999_999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Place 999999 not found"))
                .andExpect(jsonPath("$.path").value("/api/places/999999"));
    }

    @Test
    void nonNumericIdIs400() throws Exception {
        mockMvc.perform(get("/api/places/abc"))
                .andExpect(status().isBadRequest());
    }

    // ---- POST /api/places ----

    @Test
    void createsAPlace() throws Exception {
        String body = """
                {"name": "Pharmacie du Lac", "type": "PHARMACY",
                 "latitude": 36.83, "longitude": 10.23, "address": "Rue du Lac Biwa"}
                """;

        mockMvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/places/")))
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.name").value("Pharmacie du Lac"))
                .andExpect(jsonPath("$.latitude").value(36.83))
                .andExpect(jsonPath("$.address").value("Rue du Lac Biwa"));
    }

    @Test
    void createWithInvalidFieldsIs400WithDetails() throws Exception {
        String body = """
                {"name": "  ", "latitude": 120.0, "longitude": -200.0}
                """;

        mockMvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(4)))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("latitude"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("longitude"))
                .andExpect(jsonPath("$.fieldErrors[2].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[3].field").value("type"));
    }

    @Test
    void createWithMissingCoordinatesIs400() throws Exception {
        String body = """
                {"name": "La Poste", "type": "POST_OFFICE"}
                """;

        mockMvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)));
    }

    @Test
    void createWithUnknownTypeIs400() throws Exception {
        String body = """
                {"name": "Cinema", "type": "CINEMA", "latitude": 36.8, "longitude": 10.1}
                """;

        mockMvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON or invalid value in request body"));
    }

    @Test
    void createWithMalformedJsonIs400() throws Exception {
        mockMvc.perform(post("/api/places").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }

    // ---- Spring's own errors keep their status and our JSON shape ----

    @Test
    void unknownUrlIs404() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void allowsTheFrontendOriginWithCors() throws Exception {
        mockMvc.perform(options("/api/places")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void rejectsUnknownOriginsWithCors() throws Exception {
        mockMvc.perform(options("/api/places")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void healthEndpointIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void wrongHttpMethodIs405() throws Exception {
        mockMvc.perform(delete("/api/places/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }
}
