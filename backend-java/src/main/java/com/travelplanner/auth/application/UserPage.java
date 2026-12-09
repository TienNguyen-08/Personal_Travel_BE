package com.travelplanner.auth.application;

import com.travelplanner.auth.domain.UserAccount;

import java.util.List;

public record UserPage(List<UserAccount> items, long total) {
}
