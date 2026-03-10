package com.ats.applicanttracking.controller;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ats.applicanttracking.dto.CandidateMatchDto;
import com.ats.applicanttracking.dto.CompanyResponse;
import com.ats.applicanttracking.dto.JobCreateRequest;
import com.ats.applicanttracking.dto.JobResponse;
import com.ats.applicanttracking.model.Company;
import com.ats.applicanttracking.model.Job;
import com.ats.applicanttracking.model.User;
import com.ats.applicanttracking.repository.CompanyRepository;
import com.ats.applicanttracking.repository.JobRepository;
import com.ats.applicanttracking.service.CandidateMatchingService;
import com.ats.applicanttracking.service.CurrentUserService;
import com.ats.applicanttracking.service.DtoMapper;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/recruiter")
public class RecruiterApiController {

    private final CurrentUserService currentUserService;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final CandidateMatchingService candidateMatchingService;
    private final DtoMapper dtoMapper;

    public RecruiterApiController(
        CurrentUserService currentUserService,
        CompanyRepository companyRepository,
        JobRepository jobRepository,
        CandidateMatchingService candidateMatchingService,
        DtoMapper dtoMapper
    ) {
        this.currentUserService = currentUserService;
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.candidateMatchingService = candidateMatchingService;
        this.dtoMapper = dtoMapper;
    }

    @GetMapping("/companies")
    public List<CompanyResponse> companies() {
        User recruiter = currentUserService.requireRecruiter();
        return companyRepository.findByRecruiterOrderByNameAsc(recruiter).stream()
            .map(dtoMapper::toCompanyResponse)
            .toList();
    }

    @GetMapping("/jobs")
    public List<JobResponse> jobs() {
        User recruiter = currentUserService.requireRecruiter();
        return jobRepository.findByCompanyRecruiterOrderByCreatedAtDesc(recruiter).stream()
            .map(dtoMapper::toJobResponse)
            .toList();
    }

    @PostMapping("/jobs")
    public JobResponse createJob(@Valid @RequestBody JobCreateRequest request) {
        User recruiter = currentUserService.requireRecruiter();

        Company company = resolveCompany(recruiter, request);

        Job job = new Job();
        job.setTitle(request.title().trim());
        job.setDescription(request.description().trim());
        job.setRequiredSkills(request.requiredSkills() == null ? "" : request.requiredSkills().trim());
        job.setCompany(company);
        job = jobRepository.save(job);

        return dtoMapper.toJobResponse(job);
    }

    @GetMapping("/jobs/{jobId}/matches")
    public Map<String, Object> matches(@PathVariable Long jobId) {
        User recruiter = currentUserService.requireRecruiter();
        Job job = jobRepository.findByIdAndCompanyRecruiter(jobId, recruiter)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Job not found"));

        List<CandidateMatchDto> ranked = candidateMatchingService.rankCandidatesForJob(job);

        return Map.of(
            "job", dtoMapper.toJobResponse(job),
            "totalCandidates", ranked.size(),
            "candidates", ranked
        );
    }

    private Company resolveCompany(User recruiter, JobCreateRequest request) {
        if (request.companyId() != null) {
            return companyRepository.findByIdAndRecruiter(request.companyId(), recruiter)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Invalid companyId for recruiter"));
        }

        if (request.companyName() == null || request.companyName().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "companyId or companyName is required");
        }

        Company company = new Company();
        company.setName(request.companyName().trim());
        company.setRecruiter(recruiter);
        return companyRepository.save(company);
    }
}
