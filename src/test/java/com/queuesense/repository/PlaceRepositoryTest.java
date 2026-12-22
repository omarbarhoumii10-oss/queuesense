package com.queuesense.repository;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PlaceRepositoryTest {

    @Autowired
    private PlaceRepository placeRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void savesAndReloadsAPlace() {
        Place saved = placeRepository.save(
                new Place("Pharmacie Centrale", PlaceType.PHARMACY, 36.8065, 10.1815, "12 Rue de Rome"));

        // Clear the persistence context so the next read really hits the database
        entityManager.flush();
        entityManager.clear();

        Place found = placeRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getId()).isNotNull();
        assertThat(found.getName()).isEqualTo("Pharmacie Centrale");
        assertThat(found.getType()).isEqualTo(PlaceType.PHARMACY);
        assertThat(found.getLatitude()).isEqualTo(36.8065);
        assertThat(found.getLongitude()).isEqualTo(10.1815);
        assertThat(found.getAddress()).isEqualTo("12 Rue de Rome");
    }

    @Test
    void addressIsOptional() {
        Place saved = placeRepository.saveAndFlush(
                new Place("Resto U El Manar", PlaceType.UNIVERSITY_RESTAURANT, 36.84, 10.15, null));

        assertThat(placeRepository.findById(saved.getId())).get()
                .extracting(Place::getAddress).isNull();
    }

    @Test
    void findsPlacesByType() {
        placeRepository.save(new Place("Pharmacie A", PlaceType.PHARMACY, 36.80, 10.18, null));
        placeRepository.save(new Place("Pharmacie B", PlaceType.PHARMACY, 36.81, 10.19, null));
        placeRepository.save(new Place("La Poste", PlaceType.POST_OFFICE, 36.82, 10.17, null));

        List<Place> pharmacies = placeRepository.findByType(PlaceType.PHARMACY);

        assertThat(pharmacies).extracting(Place::getName)
                .containsExactlyInAnyOrder("Pharmacie A", "Pharmacie B");
        assertThat(placeRepository.findByType(PlaceType.BANK)).isEmpty();
    }

    @Test
    void searchesByNameIgnoringCase() {
        placeRepository.save(new Place("Banque de Tunisie", PlaceType.BANK, 36.80, 10.18, null));
        placeRepository.save(new Place("La Poste Lafayette", PlaceType.POST_OFFICE, 36.82, 10.17, null));

        assertThat(placeRepository.findByNameContainingIgnoreCase("BANQUE"))
                .extracting(Place::getName).containsExactly("Banque de Tunisie");
    }

    @Test
    void filtersByTypeAndNameTogether() {
        placeRepository.save(new Place("Pharmacie Centrale", PlaceType.PHARMACY, 36.80, 10.18, null));
        placeRepository.save(new Place("Pharmacie du Lac", PlaceType.PHARMACY, 36.83, 10.23, null));
        placeRepository.save(new Place("Banque Centrale", PlaceType.BANK, 36.79, 10.18, null));

        assertThat(placeRepository.findByTypeAndNameContainingIgnoreCase(PlaceType.PHARMACY, "centrale"))
                .extracting(Place::getName).containsExactly("Pharmacie Centrale");
    }
}
