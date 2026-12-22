package com.queuesense.web;

import com.queuesense.domain.PlaceType;
import com.queuesense.service.PlaceService;
import com.queuesense.web.dto.CreatePlaceRequest;
import com.queuesense.web.dto.PlaceDetailResponse;
import com.queuesense.web.dto.PlaceResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/places")
public class PlaceController {

    private final PlaceService placeService;

    public PlaceController(PlaceService placeService) {
        this.placeService = placeService;
    }

    @GetMapping
    public List<PlaceResponse> listPlaces(@RequestParam(required = false) PlaceType type,
                                          @RequestParam(required = false) String search) {
        return placeService.findPlaces(type, search);
    }

    @GetMapping("/{id}")
    public PlaceDetailResponse getPlace(@PathVariable Long id) {
        return placeService.getPlace(id);
    }

    /** 201 Created, with a Location header pointing to the new place. */
    @PostMapping
    public ResponseEntity<PlaceResponse> createPlace(@Valid @RequestBody CreatePlaceRequest request) {
        PlaceResponse created = placeService.createPlace(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }
}
