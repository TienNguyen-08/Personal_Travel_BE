package com.travelplanner.auth.api;

import com.travelplanner.auth.application.UserPage;

import java.util.List;

public record UserPageResponse(List<UserResponse> items, int page, int size, long total) {

    static UserPageResponse from(UserPage result, int page, int size) {
        return new UserPageResponse(result.items().stream().map(UserResponse::from).toList(),
                page, size, result.total());
    }
}
