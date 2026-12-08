package com.travelplanner.place.application;

import java.util.UUID;

public interface PlaceLookup {
    PlaceSummary find(UUID ownerId, UUID placeId);
}
