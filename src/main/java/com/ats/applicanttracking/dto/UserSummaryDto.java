package com.ats.applicanttracking.dto;

public record UserSummaryDto(
    Long id,
    String email,
    String role
) {
}
