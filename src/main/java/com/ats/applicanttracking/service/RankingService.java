package com.ats.applicanttracking.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

@Service
public class RankingService {

    private final ResumeParsingService resumeParsingService;
    private final OllamaAiService ollamaAiService;

    public RankingService(
        ResumeParsingService resumeParsingService,
        OllamaAiService ollamaAiService
    ) {
        this.resumeParsingService = resumeParsingService;
        this.ollamaAiService = ollamaAiService;
    }

    public MatchMetrics calculateMatch(
        String jobRequiredSkills,
        String jobDescription,
        String candidateSkillsText,
        String resumeText
    ) {
        Set<String> requiredSkills = resumeParsingService.parseSkillTextToSet(jobRequiredSkills);
        if (requiredSkills.isEmpty()) {
            requiredSkills = new HashSet<>(resumeParsingService.extractSkills(jobDescription));
        }

        Set<String> candidateSkills = resumeParsingService.parseSkillTextToSet(candidateSkillsText);
        candidateSkills.addAll(resumeParsingService.extractSkills(resumeText));

        Set<String> matchedSkills = new HashSet<>(requiredSkills);
        matchedSkills.retainAll(candidateSkills);

        Set<String> missingSkills = new HashSet<>(requiredSkills);
        missingSkills.removeAll(candidateSkills);

        double skillOverlap = requiredSkills.isEmpty()
            ? 0.0
            : ((double) matchedSkills.size()) / requiredSkills.size();

        String leftSemanticText = safe(jobDescription) + " " + safe(jobRequiredSkills);
        String rightSemanticText = safe(resumeText) + " " + safe(candidateSkillsText);

        double semanticSimilarity = ollamaAiService
            .embeddingSimilarity(leftSemanticText, rightSemanticText)
            .orElseGet(() -> cosineSimilarity(leftSemanticText, rightSemanticText));

        double score = (0.7 * skillOverlap) + (0.3 * semanticSimilarity);

        return new MatchMetrics(
            round(score * 100),
            round(skillOverlap * 100),
            round(semanticSimilarity * 100),
            matchedSkills.stream().sorted().toList(),
            missingSkills.stream().sorted().toList()
        );
    }

    public List<String> buildSuggestions(List<String> missingSkills, double score) {
        List<String> suggestions = new ArrayList<>();

        if (!missingSkills.isEmpty()) {
            suggestions.add("Add or highlight these skills: " + String.join(", ", missingSkills.stream().limit(6).toList()) + ".");
        }
        if (score < 45) {
            suggestions.add("Tailor your summary with measurable outcomes aligned to job responsibilities.");
        }
        if (score < 70) {
            suggestions.add("Add project bullets that directly map to required job skills.");
        }
        if (suggestions.isEmpty()) {
            suggestions.add("Strong profile match. Keep the resume achievements recent and specific.");
        }

        return suggestions;
    }

    private double cosineSimilarity(String firstText, String secondText) {
        List<String> firstTokens = tokenize(firstText);
        List<String> secondTokens = tokenize(secondText);
        if (firstTokens.isEmpty() || secondTokens.isEmpty()) {
            return 0.0;
        }

        Map<String, Long> firstFreq = firstTokens.stream()
            .collect(Collectors.groupingBy(token -> token, Collectors.counting()));
        Map<String, Long> secondFreq = secondTokens.stream()
            .collect(Collectors.groupingBy(token -> token, Collectors.counting()));

        Set<String> keys = new HashSet<>();
        keys.addAll(firstFreq.keySet());
        keys.addAll(secondFreq.keySet());

        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (String key : keys) {
            long a = firstFreq.getOrDefault(key, 0L);
            long b = secondFreq.getOrDefault(key, 0L);
            dot += a * b;
        }

        for (long value : firstFreq.values()) {
            normA += value * value;
        }
        for (long value : secondFreq.values()) {
            normB += value * value;
        }

        if (normA == 0 || normB == 0) {
            return 0.0;
        }

        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private List<String> tokenize(String text) {
        return List.of(safe(text).toLowerCase(Locale.ROOT).split("[^a-zA-Z0-9+#.-]+"))
            .stream()
            .map(String::trim)
            .filter(token -> token.length() > 1)
            .sorted(Comparator.naturalOrder())
            .toList();
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public record MatchMetrics(
        double score,
        double skillOverlap,
        double semanticSimilarity,
        List<String> matchedSkills,
        List<String> missingSkills
    ) {
    }
}
