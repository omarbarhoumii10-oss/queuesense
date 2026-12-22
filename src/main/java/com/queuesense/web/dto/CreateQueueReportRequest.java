package com.queuesense.web.dto;

import com.queuesense.domain.OccupancyLevel;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/places/{id}/reports. */
public record CreateQueueReportRequest(
        @NotNull OccupancyLevel occupancyLevel
) {
}
