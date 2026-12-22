package com.queuesense.web.dto;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;

/**
 * A single place with its current occupancy.
 * currentOccupancy is null when nobody has reported on this place yet.
 */
public record PlaceDetailResponse(
        Long id,
        String name,
        PlaceType type,
        double latitude,
        double longitude,
        String address,
        QueueReportResponse currentOccupancy
) {

    public static PlaceDetailResponse from(Place place, QueueReportResponse currentOccupancy) {
        return new PlaceDetailResponse(
                place.getId(),
                place.getName(),
                place.getType(),
                place.getLatitude(),
                place.getLongitude(),
                place.getAddress(),
                currentOccupancy);
    }
}
