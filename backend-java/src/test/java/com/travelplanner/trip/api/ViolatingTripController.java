package com.travelplanner.trip.api;

import com.travelplanner.place.infrastructure.PlaceRepositoryFixture;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class ViolatingTripController {
    @Autowired
    private PlaceRepositoryFixture placeRepository;

    @Value("fixture")
    private String injectedValue;

    @Autowired
    public void setPlaceRepository(PlaceRepositoryFixture placeRepository) {
        this.placeRepository = placeRepository;
    }

    @Transactional
    public void write() {
    }
}
