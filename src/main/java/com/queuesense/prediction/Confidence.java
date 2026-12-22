package com.queuesense.prediction;

/**
 * How much a prediction can be trusted, based on how much history supports it.
 * NONE means "not enough data": no value is predicted at all.
 */
public enum Confidence {
    NONE,
    LOW,
    MEDIUM,
    HIGH
}
