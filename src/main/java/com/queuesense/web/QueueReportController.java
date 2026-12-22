package com.queuesense.web;

import com.queuesense.service.QueueReportService;
import com.queuesense.web.dto.CreateQueueReportRequest;
import com.queuesense.web.dto.QueueReportResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/places/{placeId}/reports")
public class QueueReportController {

    private final QueueReportService reportService;

    public QueueReportController(QueueReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public List<QueueReportResponse> getRecentReports(@PathVariable Long placeId) {
        return reportService.getRecentReports(placeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public QueueReportResponse addReport(@PathVariable Long placeId,
                                         @Valid @RequestBody CreateQueueReportRequest request) {
        return reportService.addReport(placeId, request);
    }
}
