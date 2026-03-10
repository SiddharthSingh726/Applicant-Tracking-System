package com.ats.applicanttracking.controller;

import jakarta.validation.Valid;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ats.applicanttracking.dto.AuthResponse;
import com.ats.applicanttracking.dto.LoginRequest;
import com.ats.applicanttracking.dto.RegisterRequest;
import com.ats.applicanttracking.dto.UserSummaryDto;
import com.ats.applicanttracking.model.CandidateProfile;
import com.ats.applicanttracking.model.User;
import com.ats.applicanttracking.model.UserRole;
import com.ats.applicanttracking.repository.CandidateProfileRepository;
import com.ats.applicanttracking.repository.UserRepository;
import com.ats.applicanttracking.security.JwtService;
import com.ats.applicanttracking.service.CurrentUserService;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;

    public AuthApiController(
        AuthenticationManager authenticationManager,
        UserRepository userRepository,
        CandidateProfileRepository candidateProfileRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        CurrentUserService currentUserService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(BAD_REQUEST, "Email already registered");
        }

        UserRole role = parseRole(request.role());

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user = userRepository.save(user);

        if (role == UserRole.CANDIDATE) {
            CandidateProfile profile = new CandidateProfile();
            profile.setUser(user);
            String defaultName = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
            profile.setFullName(
                request.fullName() != null && !request.fullName().isBlank()
                    ? request.fullName().trim()
                    : defaultName
            );
            candidateProfileRepository.save(profile);
        }

        UserDetails principal = org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
            .password(user.getPasswordHash())
            .authorities("ROLE_" + user.getRole().name())
            .build();

        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", new UserSummaryDto(user.getId(), user.getEmail(), user.getRole().name()));
    }

    @GetMapping("/me")
    public UserSummaryDto me() {
        User user = currentUserService.requireCurrentUser();
        return new UserSummaryDto(user.getId(), user.getEmail(), user.getRole().name());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                request.email().trim().toLowerCase(),
                request.password()
            )
        );

        UserDetails principal = (UserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);

        User user = userRepository.findByEmailIgnoreCase(principal.getUsername())
            .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "User not found"));

        return new AuthResponse(token, "Bearer", new UserSummaryDto(user.getId(), user.getEmail(), user.getRole().name()));
    }

    private UserRole parseRole(String roleText) {
        try {
            return UserRole.valueOf(roleText.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ResponseStatusException(BAD_REQUEST, "Role must be CANDIDATE or RECRUITER");
        }
    }
}
