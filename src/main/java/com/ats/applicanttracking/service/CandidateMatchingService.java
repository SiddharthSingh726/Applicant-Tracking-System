package com.ats.applicanttracking.service;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ats.applicanttracking.dto.CandidateMatchDto;
import com.ats.applicanttracking.model.Application;
import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Job;
import com.ats.applicanttracking.model.Resume;
import com.ats.applicanttracking.repository.ApplicationRepository;
import com.ats.applicanttracking.repository.CandidateProfileRepository;
import com.ats.applicanttracking.repository.ResumeRepository;

@Service
public class CandidateMatchingService {

    private final CandidateProfileRepository candidateProfileRepository;
    private final ResumeRepository resumeRepository;
    private final ApplicationRepository applicationRepository;
    private final RankingService rankingService;

    public CandidateMatchingService(
        CandidateProfileRepository candidateProfileRepository,
        ResumeRepository resumeRepository,
        ApplicationRepository applicationRepository,
        RankingService rankingService
    ) {
        this.candidateProfileRepository = candidateProfileRepository;
        this.resumeRepository = resumeRepository;
        this.applicationRepository = applicationRepository;
        this.rankingService = rankingService;
    }

    @Transactional(readOnly = true)
    public List<CandidateMatchDto> rankCandidatesForJob(Job job) {
        List<CandidateProfile> candidates = candidateProfileRepository.findAll();

        return candidates.stream()
            .map(candidate -> toMatch(job, candidate))
            .sorted(Comparator.comparingDouble(CandidateMatchDto::getScore).reversed())
            .toList();
    }

    private CandidateMatchDto toMatch(Job job, CandidateProfile candidate) {
        Resume latestResume = resumeRepository.findTopByCandidateOrderByCreatedAtDesc(candidate).orElse(null);
        String resumeText = latestResume != null ? latestResume.getTextContent() : safe(candidate.getExperienceSummary());
        String candidateSkills = String.join(", ",
            safe(candidate.getSkillsText()),
            latestResume != null ? safe(latestResume.getExtractedSkills()) : ""
        ).trim();

        RankingService.MatchMetrics metrics = rankingService.calculateMatch(
            safe(job.getRequiredSkills()),
            safe(job.getDescription()),
            candidateSkills,
            resumeText
        );

        Application application = applicationRepository.findByCandidateAndJob(candidate, job).orElse(null);

        CandidateMatchDto dto = new CandidateMatchDto();
        dto.setCandidateId(candidate.getId());
        dto.setCandidateName(candidate.getFullName());
        dto.setCandidateEmail(candidate.getUser().getEmail());
        dto.setHasResume(latestResume != null);
        dto.setApplicationStatus(application == null ? "NOT_APPLIED" : application.getStatus().name());
        dto.setScore(metrics.score());
        dto.setSkillOverlap(metrics.skillOverlap());
        dto.setSemanticSimilarity(metrics.semanticSimilarity());
        dto.setMatchedSkills(metrics.matchedSkills());
        dto.setMissingSkills(metrics.missingSkills());
        dto.setSuggestions(rankingService.buildSuggestions(metrics.missingSkills(), metrics.score()));
        return dto;
    }

    private String safe(String input) {
        return input == null ? "" : input;
    }
}
