package com.travelplanner.trip.application;

import com.travelplanner.place.application.PlaceLookup;

import java.util.UUID;

public class AllowedTripService {
    private final PlaceLookup placeLookup;

    public AllowedTripService(PlaceLookup placeLookup) {
        this.placeLookup = placeLookup;
    }

    public String placeName(UUID ownerId, UUID placeId) {
        return placeLookup.find(ownerId, placeId).name();
    }
}
