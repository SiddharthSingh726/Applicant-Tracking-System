package com.ats.applicanttracking.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Resume;
import com.ats.applicanttracking.repository.CandidateProfileRepository;
import com.ats.applicanttracking.repository.ResumeRepository;

@Service
public class ResumeManagementService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx", "txt");

    private final ResumeRepository resumeRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final ResumeParsingService resumeParsingService;

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    public ResumeManagementService(
        ResumeRepository resumeRepository,
        CandidateProfileRepository candidateProfileRepository,
        ResumeParsingService resumeParsingService
    ) {
        this.resumeRepository = resumeRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.resumeParsingService = resumeParsingService;
    }

    public boolean isAllowedFile(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return false;
        }
        String extension = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(extension);
    }

    public Resume saveResume(MultipartFile file, CandidateProfile candidate) {
        try {
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);

            String originalName = file.getOriginalFilename() == null ? "resume" : file.getOriginalFilename();
            String extension = originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase()
                : "txt";
            String storedName = UUID.randomUUID() + "." + extension;
            Path storedPath = uploadPath.resolve(storedName);
            Files.copy(file.getInputStream(), storedPath, StandardCopyOption.REPLACE_EXISTING);

            ParsedResumeData parsed = resumeParsingService.parseResume(file);

            Resume resume = new Resume();
            resume.setCandidate(candidate);
            resume.setFileName(originalName);
            resume.setFilePath(storedPath.toString());
            resume.setTextContent(parsed.textContent());
            resume.setExtractedName(parsed.name().isBlank() ? candidate.getFullName() : parsed.name());
            resume.setExtractedEmail(parsed.email().isBlank() ? candidate.getUser().getEmail() : parsed.email());
            resume.setExtractedPhone(parsed.phone().isBlank() ? candidate.getPhone() : parsed.phone());
            resume.setExtractedSkills(String.join(", ", parsed.skills()));

            if ((candidate.getPhone() == null || candidate.getPhone().isBlank()) && !parsed.phone().isBlank()) {
                candidate.setPhone(parsed.phone());
                candidateProfileRepository.save(candidate);
            }

            return resumeRepository.save(resume);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to save resume", ex);
        }
    }
}
