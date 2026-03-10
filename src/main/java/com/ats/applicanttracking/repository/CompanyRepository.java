package com.ats.applicanttracking.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ats.applicanttracking.model.Company;
import com.ats.applicanttracking.model.User;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    List<Company> findByRecruiterOrderByNameAsc(User recruiter);
    Optional<Company> findByIdAndRecruiter(Long id, User recruiter);
}
