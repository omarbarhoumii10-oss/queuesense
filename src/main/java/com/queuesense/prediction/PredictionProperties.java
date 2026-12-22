package com.queuesense.prediction;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.ZoneId;

/**
 * Settings of the prediction baseline, under "queuesense.prediction" in application.properties.
 *
 * @param zoneId             time zone of the places: "Monday 9h" means local time
 * @param historyWeeks       how far back reports are used
 * @param halfLifeDays       a report this old counts half as much as a report made today
 * @param horizonHours       how many hours the forecast covers, starting with the current hour
 * @param minReportsPerSlot  below this, a time slot has "not enough data"
 */
@ConfigurationProperties("queuesense.prediction")
public record PredictionProperties(
        @DefaultValue("Africa/Tunis") ZoneId zoneId,
        @DefaultValue("8") int historyWeeks,
        @DefaultValue("14") double halfLifeDays,
        @DefaultValue("8") int horizonHours,
        @DefaultValue("3") int minReportsPerSlot
) {
}
