package com.ats.applicanttracking.dto;

public record CandidateProfileUpdateRequest(
    String fullName,
    String phone,
    String education,
    String experienceSummary,
    String skillsText
) {
}
