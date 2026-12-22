package com.queuesense.service;

import com.queuesense.domain.Place;
import com.queuesense.domain.QueueReport;
import com.queuesense.repository.PlaceRepository;
import com.queuesense.repository.QueueReportRepository;
import com.queuesense.web.dto.CreateQueueReportRequest;
import com.queuesense.web.dto.QueueReportResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class QueueReportService {

    private final PlaceRepository placeRepository;
    private final QueueReportRepository reportRepository;

    public QueueReportService(PlaceRepository placeRepository, QueueReportRepository reportRepository) {
        this.placeRepository = placeRepository;
        this.reportRepository = reportRepository;
    }

    /**
     * The 10 most recent reports, newest first.
     * An unknown place is a 404, not an empty list: the client should know the id is wrong.
     */
    public List<QueueReportResponse> getRecentReports(Long placeId) {
        if (!placeRepository.existsById(placeId)) {
            throw new PlaceNotFoundException(placeId);
        }
        return reportRepository.findTop10ByPlaceIdOrderByCreatedAtDesc(placeId).stream()
                .map(QueueReportResponse::from)
                .toList();
    }

    @Transactional
    public QueueReportResponse addReport(Long placeId, CreateQueueReportRequest request) {
        Place place = placeRepository.findById(placeId)
                .orElseThrow(() -> new PlaceNotFoundException(placeId));

        QueueReport saved = reportRepository.save(new QueueReport(place, request.occupancyLevel()));
        return QueueReportResponse.from(saved);
    }
}
