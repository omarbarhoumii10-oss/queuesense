package com.queuesense.domain;

/**
 * How crowded a place is, as reported by a visitor or the shop owner.
 * Declared from least to most crowded: ordinal() can be used as a score.
 */
public enum OccupancyLevel {
    EMPTY,
    LOW,
    MODERATE,
    BUSY,
    PACKED
}
