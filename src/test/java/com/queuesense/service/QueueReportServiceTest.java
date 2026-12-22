package com.queuesense.service;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.web.dto.CreateQueueReportRequest;
import com.queuesense.web.dto.QueueReportResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QueueReportServiceTest {

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private QueueReportRepository reportRepository;

    @InjectMocks
    private QueueReportService reportService;

    private static Place place(Long id) {
        Place place = new Place("Pharmacie Centrale", PlaceType.PHARMACY, 36.80, 10.18, null);
        ReflectionTestUtils.setField(place, "id", id);
        return place;
    }

    @Test
    void addReportSavesItForThePlace() {
        Place place = place(1L);
        when(placeRepository.findById(1L)).thenReturn(Optional.of(place));
        when(reportRepository.save(any(QueueReport.class))).thenAnswer(invocation -> invocation.getArgument(0));

        QueueReportResponse response = reportService.addReport(1L, new CreateQueueReportRequest(OccupancyLevel.PACKED));

        ArgumentCaptor<QueueReport> saved = ArgumentCaptor.forClass(QueueReport.class);
        verify(reportRepository).save(saved.capture());
        assertThat(saved.getValue().getPlace()).isSameAs(place);
        assertThat(saved.getValue().getOccupancyLevel()).isEqualTo(OccupancyLevel.PACKED);
        assertThat(response.placeId()).isEqualTo(1L);
        assertThat(response.occupancyLevel()).isEqualTo(OccupancyLevel.PACKED);
    }

    @Test
    void addReportOnUnknownPlaceThrowsAndSavesNothing() {
        when(placeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reportService.addReport(99L, new CreateQueueReportRequest(OccupancyLevel.LOW)))
                .isInstanceOf(PlaceNotFoundException.class);
        verify(reportRepository, never()).save(any());
    }

    @Test
    void getRecentReportsMapsThemInOrder() {
        Place place = place(1L);
        when(placeRepository.existsById(1L)).thenReturn(true);
        when(reportRepository.findTop10ByPlaceIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(
                new QueueReport(place, OccupancyLevel.BUSY, Instant.parse("2026-12-22T10:00:00Z")),
                new QueueReport(place, OccupancyLevel.LOW, Instant.parse("2026-12-22T09:00:00Z"))));

        List<QueueReportResponse> reports = reportService.getRecentReports(1L);

        assertThat(reports).extracting(QueueReportResponse::occupancyLevel)
                .containsExactly(OccupancyLevel.BUSY, OccupancyLevel.LOW);
    }

    @Test
    void getRecentReportsOnUnknownPlaceThrows() {
        when(placeRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> reportService.getRecentReports(99L))
                .isInstanceOf(PlaceNotFoundException.class);
    }
}
