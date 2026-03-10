package com.ats.applicanttracking.dto;

public record AuthResponse(
    String accessToken,
    String tokenType,
    UserSummaryDto user
) {
}
