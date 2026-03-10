package com.ats.applicanttracking.service;

import org.springframework.stereotype.Component;

import com.ats.applicanttracking.dto.ApplicationResponse;
import com.ats.applicanttracking.dto.CandidateProfileResponse;
import com.ats.applicanttracking.dto.CompanyResponse;
import com.ats.applicanttracking.dto.JobResponse;
import com.ats.applicanttracking.model.Application;
import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Company;
import com.ats.applicanttracking.model.Job;

@Component
public class DtoMapper {

    public CandidateProfileResponse toCandidateProfileResponse(CandidateProfile candidate) {
        return new CandidateProfileResponse(
            candidate.getId(),
            candidate.getFullName(),
            candidate.getUser().getEmail(),
            candidate.getPhone(),
            candidate.getEducation(),
            candidate.getExperienceSummary(),
            candidate.getSkillsText()
        );
    }

    public JobResponse toJobResponse(Job job) {
        return new JobResponse(
            job.getId(),
            job.getTitle(),
            job.getDescription(),
            job.getRequiredSkills(),
            job.getCompany().getId(),
            job.getCompany().getName(),
            job.getCreatedAt()
        );
    }

    public ApplicationResponse toApplicationResponse(Application application) {
        return new ApplicationResponse(
            application.getId(),
            application.getJob().getId(),
            application.getJob().getTitle(),
            application.getJob().getCompany().getName(),
            application.getStatus().name(),
            application.getAppliedAt()
        );
    }

    public CompanyResponse toCompanyResponse(Company company) {
        return new CompanyResponse(company.getId(), company.getName());
    }
}
