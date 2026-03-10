package com.ats.applicanttracking.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class OllamaAiService {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    @Value("${app.ai.enabled:false}")
    private boolean aiEnabled;

    @Value("${app.ai.ollama.base-url:http://localhost:11434}")
    private String baseUrl;

    @Value("${app.ai.ollama.chat-model:llama3.2:3b}")
    private String chatModel;

    @Value("${app.ai.ollama.embedding-model:nomic-embed-text}")
    private String embeddingModel;

    public OllamaAiService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();
    }

    public boolean isEnabled() {
        return aiEnabled;
    }

    public Optional<Double> embeddingSimilarity(String firstText, String secondText) {
        if (!aiEnabled) {
            return Optional.empty();
        }

        String first = sanitize(firstText);
        String second = sanitize(secondText);
        if (first.isBlank() || second.isBlank()) {
            return Optional.empty();
        }

        try {
            List<List<Double>> vectors = embedTexts(List.of(first, second));
            if (vectors.size() < 2) {
                return Optional.empty();
            }
            return Optional.of(cosine(vectors.get(0), vectors.get(1)));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    public Optional<String> generateCandidateAdvice(
        String jobTitle,
        String jobDescription,
        String resumeText,
        List<String> missingSkills
    ) {
        if (!aiEnabled) {
            return Optional.empty();
        }

        String prompt = """
            You are an ATS assistant.
            Return concise advice in plain text, max 6 bullet points.
            Focus on concrete resume improvements and missing keywords.

            Job title: %s
            Job description:
            %s

            Resume excerpt:
            %s

            Missing skills detected:
            %s
            """.formatted(
            sanitize(jobTitle),
            truncate(sanitize(jobDescription), 1600),
            truncate(sanitize(resumeText), 2200),
            missingSkills == null || missingSkills.isEmpty() ? "None provided" : String.join(", ", missingSkills)
        );

        try {
            Map<String, Object> requestBody = Map.of(
                "model", chatModel,
                "prompt", prompt,
                "stream", false
            );
            JsonNode response = postJson("/api/generate", requestBody);
            JsonNode content = response.get("response");
            if (content == null || content.asText("").isBlank()) {
                return Optional.empty();
            }
            return Optional.of(content.asText().trim());
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private List<List<Double>> embedTexts(List<String> inputs) throws IOException, InterruptedException {
        try {
            JsonNode response = postJson("/api/embed", Map.of(
                "model", embeddingModel,
                "input", inputs
            ));
            JsonNode embeddingsNode = response.get("embeddings");
            if (embeddingsNode != null && embeddingsNode.isArray()) {
                List<List<Double>> vectors = new ArrayList<>();
                for (JsonNode row : embeddingsNode) {
                    vectors.add(jsonArrayToVector(row));
                }
                return vectors;
            }
        } catch (RuntimeException ex) {
            // fallback to legacy endpoint below
        }

        List<List<Double>> vectors = new ArrayList<>();
        for (String text : inputs) {
            JsonNode response = postJson("/api/embeddings", Map.of(
                "model", embeddingModel,
                "prompt", text
            ));
            JsonNode embedding = response.get("embedding");
            if (embedding == null || !embedding.isArray()) {
                throw new IllegalStateException("Invalid embedding response from Ollama");
            }
            vectors.add(jsonArrayToVector(embedding));
        }
        return vectors;
    }

    private JsonNode postJson(String path, Map<String, Object> body) throws IOException, InterruptedException {
        String jsonBody = objectMapper.writeValueAsString(body);
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl + path))
            .header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(40))
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Ollama request failed with status " + response.statusCode());
        }

        return objectMapper.readTree(response.body());
    }

    private List<Double> jsonArrayToVector(JsonNode node) {
        List<Double> vector = new ArrayList<>();
        for (JsonNode value : node) {
            vector.add(value.asDouble());
        }
        return vector;
    }

    private double cosine(List<Double> left, List<Double> right) {
        int size = Math.min(left.size(), right.size());
        if (size == 0) {
            return 0.0;
        }

        double dot = 0.0;
        double normLeft = 0.0;
        double normRight = 0.0;
        for (int i = 0; i < size; i++) {
            double a = left.get(i);
            double b = right.get(i);
            dot += a * b;
            normLeft += a * a;
            normRight += b * b;
        }

        if (normLeft == 0 || normRight == 0) {
            return 0.0;
        }
        return dot / (Math.sqrt(normLeft) * Math.sqrt(normRight));
    }

    private String sanitize(String input) {
        return input == null ? "" : input.trim();
    }

    private String truncate(String input, int max) {
        if (input.length() <= max) {
            return input;
        }
        return input.substring(0, max);
    }
}
