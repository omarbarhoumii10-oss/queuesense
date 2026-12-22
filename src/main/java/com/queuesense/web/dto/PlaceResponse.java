package com.queuesense.web.dto;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;

/** A place, as returned in lists. */
public record PlaceResponse(
        Long id,
        String name,
        PlaceType type,
        double latitude,
        double longitude,
        String address
) {

    public static PlaceResponse from(Place place) {
        return new PlaceResponse(
                place.getId(),
                place.getName(),
                place.getType(),
                place.getLatitude(),
                place.getLongitude(),
                place.getAddress());
    }
}
