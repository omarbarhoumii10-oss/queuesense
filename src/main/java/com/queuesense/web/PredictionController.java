package com.queuesense.web;

import com.queuesense.prediction.PredictionService;
import com.queuesense.web.dto.ForecastResponse;
import com.queuesense.web.dto.WeeklyPatternResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/places/{placeId}")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    /** Next hours: observed (real) state, predicted levels, best time to go, confidence. */
    @GetMapping("/forecast")
    public ForecastResponse forecast(@PathVariable Long placeId) {
        return predictionService.forecast(placeId);
    }

    /** Typical week (7 x 24 slots), for a busy-hours dashboard. */
    @GetMapping("/patterns")
    public WeeklyPatternResponse patterns(@PathVariable Long placeId) {
        return predictionService.weeklyPatterns(placeId);
    }
}
