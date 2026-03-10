package com.ats.applicanttracking.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Resume;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    Optional<Resume> findTopByCandidateOrderByCreatedAtDesc(CandidateProfile candidate);
}
