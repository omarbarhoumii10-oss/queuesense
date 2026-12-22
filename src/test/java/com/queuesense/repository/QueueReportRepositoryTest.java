package com.queuesense.repository;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class QueueReportRepositoryTest {

    @Autowired
    private QueueReportRepository reportRepository;

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private TestEntityManager entityManager;

    private Place pharmacy;
    private Place postOffice;
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

    @BeforeEach
    void setUp() {
        pharmacy = placeRepository.save(new Place("Pharmacie Centrale", PlaceType.PHARMACY, 36.80, 10.18, null));
        postOffice = placeRepository.save(new Place("La Poste", PlaceType.POST_OFFICE, 36.82, 10.17, null));
    }

    @Test
    void fillsCreatedAtAutomatically() {
        Instant before = Instant.now().truncatedTo(ChronoUnit.MICROS);

        QueueReport saved = reportRepository.saveAndFlush(new QueueReport(pharmacy, OccupancyLevel.BUSY));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull().isAfterOrEqualTo(before);
        // Same precision as PostgreSQL, so the API returns the same value before and after a reload
        assertThat(saved.getCreatedAt().getNano() % 1_000).isZero();
    }

    @Test
    void savesAndReloadsAReportWithItsPlace() {
        QueueReport saved = reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.MODERATE));
        entityManager.flush();
        entityManager.clear();

        QueueReport found = reportRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getOccupancyLevel()).isEqualTo(OccupancyLevel.MODERATE);
        assertThat(found.getPlace().getId()).isEqualTo(pharmacy.getId());
        assertThat(found.getPlace().getName()).isEqualTo("Pharmacie Centrale");
    }

    @Test
    void rejectsAReportWithoutPlace() {
        assertThatThrownBy(() -> reportRepository.saveAndFlush(new QueueReport(null, OccupancyLevel.LOW)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findsTheLatestReportOfAPlace() {
        reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.EMPTY, now.minus(2, ChronoUnit.HOURS)));
        reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.PACKED, now.minus(5, ChronoUnit.MINUTES)));
        reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.LOW, now.minus(1, ChronoUnit.HOURS)));
        // More recent, but for another place: must be ignored
        reportRepository.save(new QueueReport(postOffice, OccupancyLevel.BUSY, now));

        assertThat(reportRepository.findFirstByPlaceIdOrderByCreatedAtDesc(pharmacy.getId()))
                .get().extracting(QueueReport::getOccupancyLevel).isEqualTo(OccupancyLevel.PACKED);
    }

    @Test
    void latestReportIsEmptyWhenThePlaceHasNoReport() {
        assertThat(reportRepository.findFirstByPlaceIdOrderByCreatedAtDesc(pharmacy.getId())).isEmpty();
    }

    @Test
    void returnsAtMostTenRecentReportsNewestFirst() {
        for (int i = 0; i < 12; i++) {
            reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.LOW, now.minus(i, ChronoUnit.MINUTES)));
        }

        List<QueueReport> recent = reportRepository.findTop10ByPlaceIdOrderByCreatedAtDesc(pharmacy.getId());

        assertThat(recent).hasSize(10);
        assertThat(recent.get(0).getCreatedAt()).isEqualTo(now);
        assertThat(recent).extracting(QueueReport::getCreatedAt)
                .isSortedAccordingTo((a, b) -> b.compareTo(a));
    }

    @Test
    void findsReportsSinceAGivenTime() {
        reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.EMPTY, now.minus(3, ChronoUnit.HOURS)));
        reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.BUSY, now.minus(30, ChronoUnit.MINUTES)));
        reportRepository.save(new QueueReport(pharmacy, OccupancyLevel.PACKED, now.minus(10, ChronoUnit.MINUTES)));

        List<QueueReport> lastHour = reportRepository.findByPlaceIdAndCreatedAtAfterOrderByCreatedAtDesc(
                pharmacy.getId(), now.minus(1, ChronoUnit.HOURS));

        assertThat(lastHour).extracting(QueueReport::getOccupancyLevel)
                .containsExactly(OccupancyLevel.PACKED, OccupancyLevel.BUSY);
    }
}
