package com.ats.applicanttracking.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ats.applicanttracking.model.Application;
import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Job;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByCandidateAndJob(CandidateProfile candidate, Job job);
    List<Application> findByCandidateOrderByAppliedAtDesc(CandidateProfile candidate);
    long countByJob(Job job);
}
