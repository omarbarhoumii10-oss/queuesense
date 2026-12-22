package com.queuesense.service;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.QueueReport;
import com.queuesense.domain.ReportSource;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.web.dto.CreatePlaceRequest;
import com.queuesense.web.dto.PlaceDetailResponse;
import com.queuesense.web.dto.PlaceResponse;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlaceServiceTest {

    @Mock
    private PlaceRepository placeRepository;

    @Mock
    private QueueReportRepository reportRepository;

    @InjectMocks
    private PlaceService placeService;

    /** Entities get their id from the database; here we set it by hand. */
    private static Place placeWithId(Long id, String name, PlaceType type) {
        Place place = new Place(name, type, 36.80, 10.18, null);
        ReflectionTestUtils.setField(place, "id", id);
        return place;
    }

    @Test
    void listsAllPlacesWithoutFilter() {
        when(placeRepository.findAll()).thenReturn(List.of(placeWithId(1L, "La Poste", PlaceType.POST_OFFICE)));

        List<PlaceResponse> result = placeService.findPlaces(null, null);

        assertThat(result).extracting(PlaceResponse::name).containsExactly("La Poste");
    }

    @Test
    void filtersByType() {
        when(placeRepository.findByType(PlaceType.PHARMACY)).thenReturn(List.of());

        placeService.findPlaces(PlaceType.PHARMACY, null);

        verify(placeRepository).findByType(PlaceType.PHARMACY);
        verifyNoMoreInteractions(placeRepository);
    }

    @Test
    void searchesByTrimmedName() {
        when(placeRepository.findByNameContainingIgnoreCase("poste")).thenReturn(List.of());

        placeService.findPlaces(null, "  poste ");

        verify(placeRepository).findByNameContainingIgnoreCase("poste");
    }

    @Test
    void combinesTypeAndSearch() {
        when(placeRepository.findByTypeAndNameContainingIgnoreCase(PlaceType.BANK, "zitouna")).thenReturn(List.of());

        placeService.findPlaces(PlaceType.BANK, "zitouna");

        verify(placeRepository).findByTypeAndNameContainingIgnoreCase(PlaceType.BANK, "zitouna");
    }

    @Test
    void blankSearchIsIgnored() {
        when(placeRepository.findAll()).thenReturn(List.of());

        placeService.findPlaces(null, "   ");

        verify(placeRepository).findAll();
        verifyNoMoreInteractions(placeRepository);
    }

    @Test
    void getPlaceIncludesTheLatestReport() {
        Place place = placeWithId(1L, "Pharmacie Centrale", PlaceType.PHARMACY);
        QueueReport latest = new QueueReport(place, OccupancyLevel.BUSY, Instant.parse("2026-12-22T09:00:00Z"));
        when(placeRepository.findById(1L)).thenReturn(Optional.of(place));
        when(reportRepository.findFirstByPlaceIdAndSourceOrderByCreatedAtDesc(1L, ReportSource.USER))
                .thenReturn(Optional.of(latest));

        PlaceDetailResponse detail = placeService.getPlace(1L);

        assertThat(detail.name()).isEqualTo("Pharmacie Centrale");
        assertThat(detail.currentOccupancy()).isNotNull();
        assertThat(detail.currentOccupancy().occupancyLevel()).isEqualTo(OccupancyLevel.BUSY);
        assertThat(detail.currentOccupancy().placeId()).isEqualTo(1L);
    }

    @Test
    void getPlaceWithoutReportHasNoCurrentOccupancy() {
        when(placeRepository.findById(1L)).thenReturn(Optional.of(placeWithId(1L, "La Poste", PlaceType.POST_OFFICE)));
        when(reportRepository.findFirstByPlaceIdAndSourceOrderByCreatedAtDesc(1L, ReportSource.USER))
                .thenReturn(Optional.empty());

        assertThat(placeService.getPlace(1L).currentOccupancy()).isNull();
    }

    @Test
    void getPlaceThrowsWhenPlaceDoesNotExist() {
        when(placeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> placeService.getPlace(99L))
                .isInstanceOf(PlaceNotFoundException.class)
                .hasMessage("Place 99 not found");
    }

    @Test
    void createPlaceSavesTrimmedValues() {
        when(placeRepository.save(any(Place.class))).thenAnswer(invocation -> {
            Place p = invocation.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 7L);
            return p;
        });
        CreatePlaceRequest request = new CreatePlaceRequest(
                "  Pharmacie du Lac ", PlaceType.PHARMACY, 36.83, 10.23, "   ");

        PlaceResponse created = placeService.createPlace(request);

        ArgumentCaptor<Place> saved = ArgumentCaptor.forClass(Place.class);
        verify(placeRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Pharmacie du Lac");
        assertThat(saved.getValue().getAddress()).isNull();
        assertThat(created.id()).isEqualTo(7L);
        assertThat(created.latitude()).isEqualTo(36.83);
    }
}
