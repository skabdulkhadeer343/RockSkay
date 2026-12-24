package com.rockskay.backend.profile.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.profile.dto.ParsedResumeResponse.ParsedEducation;
import com.rockskay.backend.profile.dto.ParsedResumeResponse.ParsedExperience;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class LlmResumeExtractor {

    private static final String GEMINI_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent?key=%s";

    private static final String SYSTEM_PROMPT = """
            Extract structured career profile details from the provided resume.
            Return ONLY JSON matching the schema. Do NOT invent companies, dates, or degrees.
            Use null or empty arrays when information is missing.
            Keep headline concise (role/specialty, max 120 chars) and bio concise (2-3 sentence summary, max 500 chars).
            Keep startYear/endYear as 4-digit years (e.g. "2022") when available.
            """;

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public boolean isConfigured() {
        AppProperties.ResumeParser cfg = appProperties.getResumeParser();
        return cfg.isEnabled()
                && cfg.getGeminiApiKey() != null
                && !cfg.getGeminiApiKey().isBlank();
    }

    public Optional<RawExtractedResume> extractFromText(String rawText) {
        if (!isConfigured() || rawText == null || rawText.isBlank()) {
            return Optional.empty();
        }
        String trimmed = rawText.length() > 16_000 ? rawText.substring(0, 16_000) : rawText;
        Map<String, Object> body = buildRequestBody(List.of(
                Map.of("text", SYSTEM_PROMPT + "\n\nResume text:\n" + trimmed)
        ));
        return callGemini(body, "GEMINI_TEXT");
    }

    public Optional<RawExtractedResume> extractFromPdfBytes(byte[] pdfBytes) {
        if (!isConfigured() || pdfBytes == null || pdfBytes.length == 0) {
            return Optional.empty();
        }
        String base64 = Base64.getEncoder().encodeToString(pdfBytes);
        Map<String, Object> body = buildRequestBody(List.of(
                Map.of("text", SYSTEM_PROMPT),
                Map.of("inline_data", Map.of(
                        "mime_type", "application/pdf",
                        "data", base64
                ))
        ));
        return callGemini(body, "GEMINI_VISION");
    }

    private Optional<RawExtractedResume> callGemini(Map<String, Object> payload, String mode) {
        AppProperties.ResumeParser cfg = appProperties.getResumeParser();
        Duration timeout = cfg.getTimeout() != null ? cfg.getTimeout() : Duration.ofSeconds(12);
        String url = String.format(GEMINI_BASE_URL, cfg.getGeminiModel(), cfg.getGeminiApiKey());

        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(timeout)
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Gemini resume parsing ({}) returned status {}", mode, response.statusCode());
                return Optional.empty();
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode textNode = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text");
            if (textNode.isMissingNode() || textNode.asText().isBlank()) {
                log.warn("Gemini resume parsing ({}) returned empty candidate text", mode);
                return Optional.empty();
            }

            JsonNode parsed = objectMapper.readTree(textNode.asText());
            return Optional.of(mapToRaw(mode, parsed));
        } catch (Exception ex) {
            log.warn("Gemini resume parsing ({}) failed; falling back to heuristics: {}",
                    mode, ex.getClass().getSimpleName());
            return Optional.empty();
        }
    }

    private Map<String, Object> buildRequestBody(List<Map<String, Object>> parts) {
        Map<String, Object> responseSchema = Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "headline", Map.of("type", "STRING", "nullable", true),
                        "bio", Map.of("type", "STRING", "nullable", true),
                        "location", Map.of("type", "STRING", "nullable", true),
                        "skills", Map.of(
                                "type", "ARRAY",
                                "items", Map.of("type", "STRING")
                        ),
                        "educations", Map.of(
                                "type", "ARRAY",
                                "items", Map.of(
                                        "type", "OBJECT",
                                        "properties", Map.of(
                                                "institutionName", Map.of("type", "STRING"),
                                                "degree", Map.of("type", "STRING", "nullable", true),
                                                "fieldOfStudy", Map.of("type", "STRING", "nullable", true),
                                                "startYear", Map.of("type", "STRING", "nullable", true),
                                                "endYear", Map.of("type", "STRING", "nullable", true),
                                                "isOngoing", Map.of("type", "BOOLEAN"),
                                                "grade", Map.of("type", "STRING", "nullable", true),
                                                "description", Map.of("type", "STRING", "nullable", true)
                                        ),
                                        "required", List.of("institutionName", "isOngoing")
                                )
                        ),
                        "experiences", Map.of(
                                "type", "ARRAY",
                                "items", Map.of(
                                        "type", "OBJECT",
                                        "properties", Map.of(
                                                "companyName", Map.of("type", "STRING"),
                                                "jobTitle", Map.of("type", "STRING"),
                                                "startYear", Map.of("type", "STRING", "nullable", true),
                                                "endYear", Map.of("type", "STRING", "nullable", true),
                                                "isCurrent", Map.of("type", "BOOLEAN"),
                                                "description", Map.of("type", "STRING", "nullable", true)
                                        ),
                                        "required", List.of("companyName", "jobTitle", "isCurrent")
                                )
                        )
                )
        );

        return Map.of(
                "contents", List.of(Map.of("parts", parts)),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json",
                        "responseSchema", responseSchema,
                        "temperature", 0.1
                )
        );
    }

    private RawExtractedResume mapToRaw(String mode, JsonNode node) {
        String headline = blankToNull(node.path("headline").asText(null));
        String bio = blankToNull(node.path("bio").asText(null));
        String location = blankToNull(node.path("location").asText(null));

        List<String> skills = new ArrayList<>();
        node.path("skills").forEach(s -> {
            String v = blankToNull(s.asText(null));
            if (v != null) skills.add(v);
        });

        List<ParsedEducation> educations = new ArrayList<>();
        node.path("educations").forEach(e -> {
            String inst = blankToNull(e.path("institutionName").asText(null));
            if (inst != null) {
                educations.add(new ParsedEducation(
                        inst,
                        blankToNull(e.path("degree").asText(null)),
                        blankToNull(e.path("fieldOfStudy").asText(null)),
                        blankToNull(e.path("startYear").asText(null)),
                        blankToNull(e.path("endYear").asText(null)),
                        e.path("isOngoing").asBoolean(false),
                        blankToNull(e.path("grade").asText(null)),
                        blankToNull(e.path("description").asText(null))
                ));
            }
        });

        List<ParsedExperience> experiences = new ArrayList<>();
        node.path("experiences").forEach(e -> {
            String company = blankToNull(e.path("companyName").asText(null));
            String title = blankToNull(e.path("jobTitle").asText(null));
            if (company != null && title != null) {
                experiences.add(new ParsedExperience(
                        company,
                        title,
                        blankToNull(e.path("startYear").asText(null)),
                        blankToNull(e.path("endYear").asText(null)),
                        e.path("isCurrent").asBoolean(false),
                        blankToNull(e.path("description").asText(null))
                ));
            }
        });

        return new RawExtractedResume(mode, headline, bio, location, skills, educations, experiences);
    }

    private String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed) ? null : trimmed;
    }

    public record RawExtractedResume(
            String parserUsed,
            String headline,
            String bio,
            String location,
            List<String> skills,
            List<ParsedEducation> educations,
            List<ParsedExperience> experiences
    ) {}
}
