package com.queuesense.simulator;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import com.queuesense.repository.PlaceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Runs once at startup, ONLY with the "simulator" profile, and never together with "prod".
 * Creates a few demo places if the database has none, then generates their history.
 */
@Component
@Profile("simulator & !prod")
public class SimulatorRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SimulatorRunner.class);

    private final PlaceRepository placeRepository;
    private final DataSimulator simulator;
    private final int weeks;
    private final long seed;

    public SimulatorRunner(PlaceRepository placeRepository, DataSimulator simulator,
                           @Value("${queuesense.simulator.weeks:6}") int weeks,
                           @Value("${queuesense.simulator.seed:42}") long seed) {
        this.placeRepository = placeRepository;
        this.simulator = simulator;
        this.weeks = weeks;
        this.seed = seed;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.warn("Simulator profile is active: generating FAKE reports. Never use this in production.");
        if (placeRepository.count() == 0) {
            placeRepository.saveAll(demoPlaces());
            log.info("Simulator: no places found, {} demo places created", demoPlaces().size());
        }
        int inserted = simulator.simulateHistory(weeks, seed);
        log.info("Simulator: done, {} simulated reports inserted over {} weeks", inserted, weeks);
    }

    /** Generic demo places around central Tunis. */
    static List<Place> demoPlaces() {
        return List.of(
                new Place("Pharmacie du Centre", PlaceType.PHARMACY, 36.8008, 10.1800, "Avenue Habib Bourguiba, Tunis"),
                new Place("Pharmacie de Lafayette", PlaceType.PHARMACY, 36.8155, 10.1810, "Lafayette, Tunis"),
                new Place("Bureau de poste Lafayette", PlaceType.POST_OFFICE, 36.8160, 10.1795, "Lafayette, Tunis"),
                new Place("Agence bancaire Bab Bhar", PlaceType.BANK, 36.7990, 10.1790, "Bab Bhar, Tunis"),
                new Place("Restaurant universitaire El Manar", PlaceType.UNIVERSITY_RESTAURANT, 36.8380, 10.1470, "Campus El Manar, Tunis"),
                new Place("Municipalité - guichet état civil", PlaceType.ADMINISTRATION, 36.7985, 10.1700, "Kasbah, Tunis"),
                new Place("Épicerie du quartier", PlaceType.OTHER, 36.8100, 10.1850, null));
    }
}
