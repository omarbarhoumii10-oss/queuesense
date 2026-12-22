package com.queuesense.web.dto;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.QueueReport;
import com.queuesense.domain.ReportSource;

import java.time.Instant;

public record QueueReportResponse(
        Long id,
        Long placeId,
        OccupancyLevel occupancyLevel,
        Instant createdAt,
        ReportSource source
) {

    public static QueueReportResponse from(QueueReport report) {
        return new QueueReportResponse(
                report.getId(),
                report.getPlace().getId(),
                report.getOccupancyLevel(),
                report.getCreatedAt(),
                report.getSource());
    }
}
