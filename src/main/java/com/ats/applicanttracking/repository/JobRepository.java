package com.ats.applicanttracking.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ats.applicanttracking.model.Company;
import com.ats.applicanttracking.model.Job;
import com.ats.applicanttracking.model.User;

public interface JobRepository extends JpaRepository<Job, Long> {
    List<Job> findByCompanyInOrderByCreatedAtDesc(List<Company> companies);
    List<Job> findAllByOrderByCreatedAtDesc();
    List<Job> findByCompanyRecruiterOrderByCreatedAtDesc(User recruiter);
    Optional<Job> findByIdAndCompanyRecruiter(Long id, User recruiter);
}
