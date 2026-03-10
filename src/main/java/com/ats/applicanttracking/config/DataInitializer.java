package com.ats.applicanttracking.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.Company;
import com.ats.applicanttracking.model.Job;
import com.ats.applicanttracking.model.User;
import com.ats.applicanttracking.model.UserRole;
import com.ats.applicanttracking.repository.CandidateProfileRepository;
import com.ats.applicanttracking.repository.CompanyRepository;
import com.ats.applicanttracking.repository.JobRepository;
import com.ats.applicanttracking.repository.UserRepository;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedData(
        UserRepository userRepository,
        CandidateProfileRepository candidateProfileRepository,
        CompanyRepository companyRepository,
        JobRepository jobRepository,
        PasswordEncoder passwordEncoder
    ) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            User recruiter = new User();
            recruiter.setEmail("recruiter@ats.local");
            recruiter.setPasswordHash(passwordEncoder.encode("password123"));
            recruiter.setRole(UserRole.RECRUITER);
            userRepository.save(recruiter);

            Company company = new Company();
            company.setName("Vertex Talent");
            company.setRecruiter(recruiter);
            companyRepository.save(company);

            Job job1 = new Job();
            job1.setTitle("Java Backend Engineer");
            job1.setDescription("Build scalable Spring Boot APIs, work with PostgreSQL, Docker, and cloud deployments.");
            job1.setRequiredSkills("java, spring boot, sql, docker, aws");
            job1.setCompany(company);
            jobRepository.save(job1);

            Job job2 = new Job();
            job2.setTitle("NLP Engineer");
            job2.setDescription("Implement resume parsing, ranking logic, and ML pipelines for ATS insights.");
            job2.setRequiredSkills("python, nlp, machine learning, java");
            job2.setCompany(company);
            jobRepository.save(job2);

            User candidate = new User();
            candidate.setEmail("candidate@ats.local");
            candidate.setPasswordHash(passwordEncoder.encode("password123"));
            candidate.setRole(UserRole.CANDIDATE);
            userRepository.save(candidate);

            CandidateProfile profile = new CandidateProfile();
            profile.setUser(candidate);
            profile.setFullName("Demo Candidate");
            profile.setSkillsText("java, spring boot, sql, docker");
            profile.setExperienceSummary("2 years building backend APIs in Java and Spring Boot.");
            candidateProfileRepository.save(profile);
        };
    }
}
