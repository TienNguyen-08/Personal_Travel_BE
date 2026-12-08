package com.travelplanner.shared.error;

public record ValidationIssue(String field, String message) {
}
