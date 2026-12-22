package com.queuesense.web.dto;

import com.queuesense.domain.PlaceType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/places.
 * Coordinates are Double (not double) so a missing value is rejected
 * instead of silently becoming 0.0.
 */
public record CreatePlaceRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull PlaceType type,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Size(max = 255) String address
) {
}
