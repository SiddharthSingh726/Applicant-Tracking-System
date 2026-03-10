package com.ats.applicanttracking.dto;

public record JobRecommendationResponse(
    JobResponse job,
    double score
) {
}
