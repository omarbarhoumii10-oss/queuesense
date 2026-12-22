package com.queuesense.service;

/** Thrown when a place id does not exist. Mapped to HTTP 404. */
public class PlaceNotFoundException extends RuntimeException {

    public PlaceNotFoundException(Long id) {
        super("Place " + id + " not found");
    }
}
