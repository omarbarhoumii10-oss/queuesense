package com.queuesense.prediction;

import com.queuesense.domain.OccupancyLevel;

import java.time.Instant;

/** The two columns of a report that the prediction needs. */
public record OccupancySample(Instant createdAt, OccupancyLevel occupancyLevel) {
}
