package com.queuesense.simulator;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.ReportSource;
import com.queuesense.prediction.PredictionProperties;
import com.queuesense.repository.PlaceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.Random;

/**
 * Generates a fake but plausible history of reports, for development only.
 * Every generated row has source = SIMULATED, so it can be told apart from real data
 * (and deleted with: DELETE FROM queue_reports WHERE source = 'SIMULATED').
 */
@Service
public class DataSimulator {

    private static final Logger log = LoggerFactory.getLogger(DataSimulator.class);
    private static final String INSERT_SQL =
            "INSERT INTO queue_reports (place_id, occupancy_level, created_at, source) VALUES (?, ?, ?, ?)";
    private static final int BATCH_SIZE = 500;

    private final PlaceRepository placeRepository;
    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;
    private final ZoneId zone;

    public DataSimulator(PlaceRepository placeRepository, JdbcTemplate jdbcTemplate,
                         Clock clock, PredictionProperties properties) {
        this.placeRepository = placeRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
        this.zone = properties.zoneId();
    }

    /**
     * Fills the last {@code weeks} weeks for every place that has no simulated data yet.
     * The same seed always produces the same history.
     *
     * @return the number of reports inserted
     */
    @Transactional
    public int simulateHistory(int weeks, long seed) {
        Random random = new Random(seed);
        int total = 0;
        for (Place place : placeRepository.findAll()) {
            if (hasSimulatedData(place.getId())) {
                log.info("Simulator: '{}' already has simulated data, skipped", place.getName());
                continue;
            }
            List<Object[]> rows = generate(place, weeks, random);
            jdbcTemplate.batchUpdate(INSERT_SQL, rows, BATCH_SIZE, (ps, row) -> {
                ps.setLong(1, (Long) row[0]);
                ps.setString(2, (String) row[1]);
                ps.setObject(3, row[2]);
                ps.setString(4, ReportSource.SIMULATED.name());
            });
            log.info("Simulator: {} reports generated for '{}' ({})", rows.size(), place.getName(), place.getType());
            total += rows.size();
        }
        return total;
    }

    private boolean hasSimulatedData(Long placeId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM queue_reports WHERE place_id = ? AND source = ?",
                Integer.class, placeId, ReportSource.SIMULATED.name());
        return count != null && count > 0;
    }

    /** One row per report: {placeId, level name, time in UTC}. */
    private List<Object[]> generate(Place place, int weeks, Random random) {
        Instant now = clock.instant();
        ZonedDateTime slot = now.atZone(zone).minusWeeks(weeks).truncatedTo(ChronoUnit.HOURS);
        List<Object[]> rows = new ArrayList<>();

        while (slot.toInstant().isBefore(now)) {
            OptionalDouble expected = TrafficPatterns.expectedScore(place.getType(), slot);
            if (expected.isPresent()) {
                double score = expected.getAsDouble();
                // Busier hours get a few more reports, like in real life
                int reports = 1 + random.nextInt(3) + (score >= 2.5 ? 1 : 0);
                for (int i = 0; i < reports; i++) {
                    Instant at = slot.plusMinutes(random.nextInt(60)).plusSeconds(random.nextInt(60)).toInstant();
                    if (at.isAfter(now)) {
                        continue;
                    }
                    // Noise: people do not all see the same queue the same way
                    long level = Math.round(score + random.nextGaussian() * 0.6);
                    OccupancyLevel occupancy = OccupancyLevel.values()[(int) Math.max(0, Math.min(4, level))];
                    rows.add(new Object[]{place.getId(), occupancy.name(), OffsetDateTime.ofInstant(at, ZoneOffset.UTC)});
                }
            }
            slot = slot.plusHours(1);
        }
        return rows;
    }
}
