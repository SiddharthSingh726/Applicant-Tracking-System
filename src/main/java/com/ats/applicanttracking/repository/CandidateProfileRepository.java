package com.ats.applicanttracking.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.User;

public interface CandidateProfileRepository extends JpaRepository<CandidateProfile, Long> {
    Optional<CandidateProfile> findByUser(User user);
}
