package com.travelplanner.auth.api;

public record CsrfResponse(String headerName, String token) {
}
