package com.queuesense.web.dto;

import com.queuesense.domain.OccupancyLevel;
import com.queuesense.domain.QueueReport;

import java.time.Instant;

public record QueueReportResponse(
        Long id,
        Long placeId,
        OccupancyLevel occupancyLevel,
        Instant createdAt
) {

    public static QueueReportResponse from(QueueReport report) {
        return new QueueReportResponse(
                report.getId(),
                report.getPlace().getId(),
                report.getOccupancyLevel(),
                report.getCreatedAt());
    }
}
