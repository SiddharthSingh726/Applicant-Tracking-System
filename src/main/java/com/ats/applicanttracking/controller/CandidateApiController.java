package com.ats.applicanttracking.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.ats.applicanttracking.dto.ApplicationResponse;
import com.ats.applicanttracking.dto.AiSuggestionResponse;
import com.ats.applicanttracking.dto.CandidateProfileResponse;
import com.ats.applicanttracking.dto.CandidateProfileUpdateRequest;
import com.ats.applicanttracking.dto.JobRecommendationResponse;
import com.ats.applicanttracking.dto.MessageResponse;
import com.ats.applicanttracking.dto.ResumeParseResult;
import com.ats.applicanttracking.model.Application;
import com.ats.applicanttracking.model.ApplicationStatus;
import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Job;
import com.ats.applicanttracking.model.Resume;
import com.ats.applicanttracking.repository.ApplicationRepository;
import com.ats.applicanttracking.repository.CandidateProfileRepository;
import com.ats.applicanttracking.repository.JobRepository;
import com.ats.applicanttracking.repository.ResumeRepository;
import com.ats.applicanttracking.service.CurrentUserService;
import com.ats.applicanttracking.service.DtoMapper;
import com.ats.applicanttracking.service.OllamaAiService;
import com.ats.applicanttracking.service.RankingService;
import com.ats.applicanttracking.service.ResumeManagementService;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/candidate")
public class CandidateApiController {

    private final CurrentUserService currentUserService;
    private final CandidateProfileRepository candidateProfileRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeManagementService resumeManagementService;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final RankingService rankingService;
    private final OllamaAiService ollamaAiService;
    private final DtoMapper dtoMapper;

    public CandidateApiController(
        CurrentUserService currentUserService,
        CandidateProfileRepository candidateProfileRepository,
        ResumeRepository resumeRepository,
        ResumeManagementService resumeManagementService,
        JobRepository jobRepository,
        ApplicationRepository applicationRepository,
        RankingService rankingService,
        OllamaAiService ollamaAiService,
        DtoMapper dtoMapper
    ) {
        this.currentUserService = currentUserService;
        this.candidateProfileRepository = candidateProfileRepository;
        this.resumeRepository = resumeRepository;
        this.resumeManagementService = resumeManagementService;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.rankingService = rankingService;
        this.ollamaAiService = ollamaAiService;
        this.dtoMapper = dtoMapper;
    }

    @GetMapping("/profile")
    public CandidateProfileResponse profile() {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();
        return dtoMapper.toCandidateProfileResponse(candidate);
    }

    @PutMapping("/profile")
    public CandidateProfileResponse updateProfile(@RequestBody CandidateProfileUpdateRequest request) {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();

        if (request.fullName() != null && !request.fullName().isBlank()) {
            candidate.setFullName(request.fullName().trim());
        }

        candidate.setPhone(trim(request.phone()));
        candidate.setEducation(trim(request.education()));
        candidate.setExperienceSummary(trim(request.experienceSummary()));
        candidate.setSkillsText(trim(request.skillsText()));

        candidate = candidateProfileRepository.save(candidate);
        return dtoMapper.toCandidateProfileResponse(candidate);
    }

    @PostMapping("/resumes/upload")
    public ResumeParseResult uploadResume(@RequestParam("file") MultipartFile file) {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "file is required");
        }
        if (!resumeManagementService.isAllowedFile(file.getOriginalFilename())) {
            throw new ResponseStatusException(BAD_REQUEST, "Unsupported format. Use PDF, DOCX, or TXT.");
        }

        Resume resume = resumeManagementService.saveResume(file, candidate);

        ResumeParseResult response = new ResumeParseResult();
        response.setResumeId(resume.getId());
        response.setFileName(resume.getFileName());
        response.setName(resume.getExtractedName());
        response.setEmail(resume.getExtractedEmail());
        response.setPhone(resume.getExtractedPhone());
        response.setSkills(splitSkills(resume.getExtractedSkills()));
        return response;
    }

    @GetMapping("/resumes/latest")
    public ResumeParseResult latestResume() {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();
        Resume resume = resumeRepository.findTopByCandidateOrderByCreatedAtDesc(candidate)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "No resume found"));

        ResumeParseResult response = new ResumeParseResult();
        response.setResumeId(resume.getId());
        response.setFileName(resume.getFileName());
        response.setName(resume.getExtractedName());
        response.setEmail(resume.getExtractedEmail());
        response.setPhone(resume.getExtractedPhone());
        response.setSkills(splitSkills(resume.getExtractedSkills()));
        return response;
    }

    @GetMapping("/applications")
    public List<ApplicationResponse> applications() {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();
        return applicationRepository.findByCandidateOrderByAppliedAtDesc(candidate).stream()
            .map(dtoMapper::toApplicationResponse)
            .toList();
    }

    @PostMapping("/jobs/{jobId}/apply")
    public MessageResponse apply(@PathVariable Long jobId) {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Job not found"));

        if (applicationRepository.findByCandidateAndJob(candidate, job).isPresent()) {
            throw new ResponseStatusException(BAD_REQUEST, "Already applied to this job");
        }

        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);
        application.setStatus(ApplicationStatus.SUBMITTED);
        applicationRepository.save(application);

        return new MessageResponse("Application submitted");
    }

    @GetMapping("/recommendations")
    public List<JobRecommendationResponse> recommendations() {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();
        Resume latestResume = resumeRepository.findTopByCandidateOrderByCreatedAtDesc(candidate).orElse(null);

        String candidateText = latestResume == null
            ? safe(candidate.getExperienceSummary())
            : safe(latestResume.getTextContent());

        String candidateSkills = String.join(", ",
            safe(candidate.getSkillsText()),
            latestResume == null ? "" : safe(latestResume.getExtractedSkills())
        );

        return jobRepository.findAllByOrderByCreatedAtDesc().stream()
            .map(job -> {
                RankingService.MatchMetrics match = rankingService.calculateMatch(
                    safe(job.getRequiredSkills()),
                    safe(job.getDescription()),
                    candidateSkills,
                    candidateText
                );
                return new JobRecommendationResponse(dtoMapper.toJobResponse(job), match.score());
            })
            .sorted((left, right) -> Double.compare(right.score(), left.score()))
            .limit(20)
            .toList();
    }

    @GetMapping("/jobs/{jobId}/ai-suggestion")
    public AiSuggestionResponse aiSuggestion(@PathVariable Long jobId) {
        CandidateProfile candidate = currentUserService.requireCandidateProfile();
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Job not found"));

        Resume latestResume = resumeRepository.findTopByCandidateOrderByCreatedAtDesc(candidate).orElse(null);
        String resumeText = latestResume == null
            ? safe(candidate.getExperienceSummary())
            : safe(latestResume.getTextContent());
        String candidateSkills = String.join(", ",
            safe(candidate.getSkillsText()),
            latestResume == null ? "" : safe(latestResume.getExtractedSkills())
        );

        RankingService.MatchMetrics match = rankingService.calculateMatch(
            safe(job.getRequiredSkills()),
            safe(job.getDescription()),
            candidateSkills,
            resumeText
        );

        String fallbackAdvice = String.join(" ", rankingService.buildSuggestions(match.missingSkills(), match.score()));
        String aiAdvice = ollamaAiService.generateCandidateAdvice(
            safe(job.getTitle()),
            safe(job.getDescription() + "\nRequired Skills: " + safe(job.getRequiredSkills())),
            resumeText,
            match.missingSkills()
        ).orElse(fallbackAdvice);

        String source = ollamaAiService.isEnabled() ? "ollama-or-fallback" : "rule-based";
        if (ollamaAiService.isEnabled() && !aiAdvice.equals(fallbackAdvice)) {
            source = "ollama";
        }

        return new AiSuggestionResponse(
            job.getId(),
            job.getTitle(),
            source,
            aiAdvice
        );
    }

    private List<String> splitSkills(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return List.of(csv.split(","))
            .stream()
            .map(String::trim)
            .filter(skill -> !skill.isBlank())
            .toList();
    }

    private String safe(String input) {
        return input == null ? "" : input;
    }

    private String trim(String input) {
        return input == null ? "" : input.trim();
    }
}
