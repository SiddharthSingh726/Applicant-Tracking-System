package com.ats.applicanttracking.dto;

import jakarta.validation.constraints.NotBlank;

public record JobCreateRequest(
    @NotBlank String title,
    @NotBlank String description,
    String requiredSkills,
    Long companyId,
    String companyName
) {
}
