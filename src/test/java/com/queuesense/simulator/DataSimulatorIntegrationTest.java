package com.queuesense.simulator;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.ReportSource;
import com.queuesense.prediction.Confidence;
import com.queuesense.prediction.PredictionService;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.web.dto.WeeklyPatternResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DataSimulatorIntegrationTest {

    @Autowired
    private DataSimulator simulator;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private QueueReportRepository reportRepository;

    @Autowired
    private PredictionService predictionService;

    @Autowired
    private ApplicationContext context;

    @Test
    void generatesSimulatedHistoryOnlyOnce() {
        placeRepository.save(new Place("Pharmacie test", PlaceType.PHARMACY, 36.8, 10.18, null));

        int inserted = simulator.simulateHistory(2, 42);

        assertThat(inserted).isGreaterThan(100);
        assertThat(reportRepository.findAll()).allSatisfy(
                report -> assertThat(report.getSource()).isEqualTo(ReportSource.SIMULATED));
        // Running it again does not duplicate the history
        assertThat(simulator.simulateHistory(2, 42)).isZero();
    }

    @Test
    void simulatedDataProducesCrediblePatterns() {
        Place resto = placeRepository.save(
                new Place("Resto U test", PlaceType.UNIVERSITY_RESTAURANT, 36.84, 10.15, null));

        simulator.simulateHistory(6, 42);
        WeeklyPatternResponse patterns = predictionService.weeklyPatterns(resto.getId());

        WeeklyPatternResponse.DayPattern tuesday = patterns.days().get(DayOfWeek.TUESDAY.ordinal());
        assertThat(tuesday.hours().get(12).score()).isGreaterThan(tuesday.hours().get(11).score());
        assertThat(tuesday.hours().get(12).confidence()).isNotEqualTo(Confidence.NONE);
        // Closed on Sunday: no data, so no made-up value
        WeeklyPatternResponse.DayPattern sunday = patterns.days().get(DayOfWeek.SUNDAY.ordinal());
        assertThat(sunday.hours()).allSatisfy(hour -> assertThat(hour.typicalLevel()).isNull());
    }

    @Test
    void simulatorDoesNotRunWithoutItsProfile() {
        assertThat(context.getBeansOfType(SimulatorRunner.class)).isEmpty();
    }
}
