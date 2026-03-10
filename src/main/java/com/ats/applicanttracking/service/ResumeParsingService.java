package com.ats.applicanttracking.service;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeParsingService {

    private static final Set<String> SKILL_KEYWORDS = Set.of(
        "java", "python", "javascript", "typescript", "spring", "spring boot", "flask", "django",
        "react", "angular", "node", "node.js", "sql", "postgresql", "mysql", "mongodb", "redis",
        "elasticsearch", "docker", "kubernetes", "aws", "azure", "gcp", "graphql", "rest",
        "microservices", "hibernate", "jpa", "machine learning", "nlp", "tensorflow", "pytorch",
        "git", "jenkins", "github actions", "ci/cd"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?\\d[\\d\\s().-]{8,}\\d)");
    private final Tika tika = new Tika();

    public ParsedResumeData parseResume(MultipartFile file) {
        try {
            String text = tika.parseToString(file.getInputStream());
            String normalizedText = text == null ? "" : text.trim();
            return new ParsedResumeData(
                normalizedText,
                extractName(normalizedText),
                extractEmail(normalizedText),
                extractPhone(normalizedText),
                extractSkills(normalizedText)
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Could not parse resume file", ex);
        }
    }

    public String extractEmail(String text) {
        Matcher matcher = EMAIL_PATTERN.matcher(text == null ? "" : text);
        return matcher.find() ? matcher.group() : "";
    }

    public String extractPhone(String text) {
        Matcher matcher = PHONE_PATTERN.matcher(text == null ? "" : text);
        return matcher.find() ? matcher.group().trim() : "";
    }

    public String extractName(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        for (String line : text.split("\\R")) {
            String cleaned = line.trim();
            if (cleaned.isEmpty()) {
                continue;
            }
            if (cleaned.matches("[A-Za-z][A-Za-z .'-]{1,60}")) {
                int words = cleaned.split("\\s+").length;
                if (words >= 2 && words <= 4) {
                    return cleaned;
                }
            }
        }
        return "";
    }

    public List<String> extractSkills(String text) {
        String content = text == null ? "" : text.toLowerCase(Locale.ROOT);
        return SKILL_KEYWORDS.stream()
            .filter(content::contains)
            .sorted()
            .toList();
    }

    public Set<String> parseSkillTextToSet(String skillsText) {
        if (skillsText == null || skillsText.isBlank()) {
            return new LinkedHashSet<>();
        }

        return Arrays.stream(skillsText.toLowerCase(Locale.ROOT).split("[,\\n;/|]+"))
            .map(String::trim)
            .filter(token -> !token.isEmpty())
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
