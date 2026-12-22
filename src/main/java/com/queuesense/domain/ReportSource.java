package com.queuesense.domain;

/**
 * Where a report comes from.
 * SIMULATED reports are generated in dev to test predictions; they are never
 * shown as a real, current observation.
 */
public enum ReportSource {
    USER,
    SIMULATED
}
