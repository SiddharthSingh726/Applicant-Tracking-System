package com.ats.applicanttracking.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.User;
import com.ats.applicanttracking.model.UserRole;
import com.ats.applicanttracking.repository.CandidateProfileRepository;
import com.ats.applicanttracking.repository.UserRepository;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;

    public CurrentUserService(
        UserRepository userRepository,
        CandidateProfileRepository candidateProfileRepository
    ) {
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
    }

    public User requireCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalStateException("No authenticated user context found");
        }

        return userRepository.findByEmailIgnoreCase(authentication.getName())
            .orElseThrow(() -> new IllegalStateException("Authenticated user not found in database"));
    }

    public User requireRecruiter() {
        User user = requireCurrentUser();
        if (user.getRole() != UserRole.RECRUITER) {
            throw new ResponseStatusException(FORBIDDEN, "Recruiter role required");
        }
        return user;
    }

    public CandidateProfile requireCandidateProfile() {
        User user = requireCurrentUser();
        if (user.getRole() != UserRole.CANDIDATE) {
            throw new ResponseStatusException(FORBIDDEN, "Candidate role required");
        }
        return candidateProfileRepository.findByUser(user)
            .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Candidate profile not found"));
    }
}
