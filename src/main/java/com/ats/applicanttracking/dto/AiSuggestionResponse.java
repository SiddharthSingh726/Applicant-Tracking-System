package com.ats.applicanttracking.dto;

public record AiSuggestionResponse(
    Long jobId,
    String jobTitle,
    String source,
    String suggestion
) {
}
