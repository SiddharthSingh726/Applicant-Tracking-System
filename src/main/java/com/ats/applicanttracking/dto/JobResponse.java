package com.ats.applicanttracking.dto;

import java.time.LocalDateTime;

public record JobResponse(
    Long id,
    String title,
    String description,
    String requiredSkills,
    Long companyId,
    String companyName,
    LocalDateTime createdAt
) {
}
