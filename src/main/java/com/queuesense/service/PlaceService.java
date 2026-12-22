package com.queuesense.service;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.domain.ReportSource;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.web.dto.CreatePlaceRequest;
import com.queuesense.web.dto.PlaceDetailResponse;
import com.queuesense.web.dto.PlaceResponse;
import com.queuesense.web.dto.QueueReportResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PlaceService {

    private final PlaceRepository placeRepository;
    private final QueueReportRepository reportRepository;

    public PlaceService(PlaceRepository placeRepository, QueueReportRepository reportRepository) {
        this.placeRepository = placeRepository;
        this.reportRepository = reportRepository;
    }

    /**
     * Lists places. Both filters are optional; a blank search counts as no search.
     */
    public List<PlaceResponse> findPlaces(PlaceType type, String search) {
        boolean hasSearch = search != null && !search.isBlank();
        String term = hasSearch ? search.trim() : null;

        List<Place> places;
        if (type != null && hasSearch) {
            places = placeRepository.findByTypeAndNameContainingIgnoreCase(type, term);
        } else if (type != null) {
            places = placeRepository.findByType(type);
        } else if (hasSearch) {
            places = placeRepository.findByNameContainingIgnoreCase(term);
        } else {
            places = placeRepository.findAll();
        }
        return places.stream().map(PlaceResponse::from).toList();
    }

    /**
     * A place with its latest real report, or PlaceNotFoundException.
     * Simulated reports are ignored: they must never look like a live observation.
     */
    public PlaceDetailResponse getPlace(Long id) {
        Place place = placeRepository.findById(id)
                .orElseThrow(() -> new PlaceNotFoundException(id));

        QueueReportResponse current = reportRepository.findFirstByPlaceIdAndSourceOrderByCreatedAtDesc(id, ReportSource.USER)
                .map(QueueReportResponse::from)
                .orElse(null);

        return PlaceDetailResponse.from(place, current);
    }

    @Transactional
    public PlaceResponse createPlace(CreatePlaceRequest request) {
        Place place = new Place(
                request.name().trim(),
                request.type(),
                request.latitude(),
                request.longitude(),
                normalizeAddress(request.address()));
        return PlaceResponse.from(placeRepository.save(place));
    }

    /** A blank address is stored as "no address". */
    private static String normalizeAddress(String address) {
        return address == null || address.isBlank() ? null : address.trim();
    }
}
