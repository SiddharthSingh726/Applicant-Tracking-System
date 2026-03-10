package com.ats.applicanttracking.dto;

public record CandidateProfileResponse(
    Long id,
    String fullName,
    String email,
    String phone,
    String education,
    String experienceSummary,
    String skillsText
) {
}
