package com.queuesense.config;

import com.queuesense.prediction.PredictionProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(PredictionProperties.class)
public class TimeConfig {

    /**
     * The current time comes from this bean instead of Instant.now(),
     * so tests can use a fixed clock.
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
