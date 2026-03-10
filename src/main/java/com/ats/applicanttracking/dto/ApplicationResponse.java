package com.ats.applicanttracking.dto;

import java.time.LocalDateTime;

public record ApplicationResponse(
    Long applicationId,
    Long jobId,
    String jobTitle,
    String companyName,
    String status,
    LocalDateTime appliedAt
) {
}
