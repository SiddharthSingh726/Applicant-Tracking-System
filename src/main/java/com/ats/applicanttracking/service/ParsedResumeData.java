package com.ats.applicanttracking.service;

import java.util.List;

public record ParsedResumeData(
    String textContent,
    String name,
    String email,
    String phone,
    List<String> skills
) {
}
