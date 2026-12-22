package com.queuesense.repository;

import com.queuesense.domain.Place;
import com.queuesense.domain.PlaceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    List<Place> findByType(PlaceType type);

    /** Case-insensitive search on the name, for a search bar. */
    List<Place> findByNameContainingIgnoreCase(String name);

    /** Both filters at once, e.g. pharmacies whose name contains "centrale". */
    List<Place> findByTypeAndNameContainingIgnoreCase(PlaceType type, String name);
}
