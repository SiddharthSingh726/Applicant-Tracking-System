package com.ats.applicanttracking.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ats.applicanttracking.dto.JobResponse;
import com.ats.applicanttracking.repository.JobRepository;
import com.ats.applicanttracking.service.DtoMapper;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/jobs")
public class JobApiController {

    private final JobRepository jobRepository;
    private final DtoMapper dtoMapper;

    public JobApiController(JobRepository jobRepository, DtoMapper dtoMapper) {
        this.jobRepository = jobRepository;
        this.dtoMapper = dtoMapper;
    }

    @GetMapping
    public List<JobResponse> listJobs() {
        return jobRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(dtoMapper::toJobResponse)
            .toList();
    }

    @GetMapping("/{jobId}")
    public JobResponse getJob(@PathVariable Long jobId) {
        return jobRepository.findById(jobId)
            .map(dtoMapper::toJobResponse)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Job not found"));
    }
}
