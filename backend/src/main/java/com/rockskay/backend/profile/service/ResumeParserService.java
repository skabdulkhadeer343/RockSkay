package com.rockskay.backend.profile.service;

import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.profile.dto.ParsedResumeResponse;
import com.rockskay.backend.profile.dto.ParsedResumeResponse.ParsedEducation;
import com.rockskay.backend.profile.dto.ParsedResumeResponse.ParsedExperience;
import com.rockskay.backend.profile.dto.SkillResponse;
import com.rockskay.backend.profile.entity.Location;
import com.rockskay.backend.profile.entity.Skill;
import com.rockskay.backend.profile.repository.LocationRepository;
import com.rockskay.backend.profile.repository.SkillRepository;
import com.rockskay.backend.profile.service.LlmResumeExtractor.RawExtractedResume;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeParserService {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int MIN_USABLE_TEXT_LENGTH = 40;
    private static final int MAX_UNMATCHED_SKILLS = 10;

    private static final Pattern YEAR_RANGE_PATTERN = Pattern.compile(
            "(?:(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\.?\\s+|\\d{1,2}/)?((?:19|20)\\d{2})\\s*(?:[-–—]|\\bto\\b)\\s*(?:(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\.?\\s+|\\d{1,2}/)?((?:19|20)\\d{2}|present|current|ongoing|till\\s*date)",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DEGREE_PATTERN = Pattern.compile(
            "\\b(B\\.?\\s?Tech|B\\.?\\s?E\\.?|M\\.?\\s?Tech|M\\.?\\s?E\\.?|B\\.?\\s?Sc|M\\.?\\s?Sc|B\\.?\\s?Com|M\\.?\\s?Com|BBA|MBA|BCA|MCA|Bachelor(?:'s)?|Master(?:'s)?|Ph\\.?\\s?D\\.?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern CITY_STATE_PATTERN = Pattern.compile(
            "\\b([A-Z][a-zA-Z]+(?:\\s[A-Z][a-zA-Z]+)?),\\s*([A-Z][a-zA-Z]+(?:\\s[A-Z][a-zA-Z]+)?)\\b"
    );

    private static final Pattern HEADLINE_KEYWORDS = Pattern.compile(
            "\\b(engineer|developer|architect|designer|analyst|manager|scientist|consultant|intern|student|specialist|administrator|lead|full[- ]?stack|backend|frontend|devops|qa)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final SkillRepository skillRepository;
    private final LocationRepository locationRepository;
    private final LlmResumeExtractor llmResumeExtractor;
    private final AppProperties appProperties;

    public ParsedResumeResponse parseResume(MultipartFile file) {
        byte[] bytes = readAndValidatePdf(file);
        String extractedText = extractTextWithPdfBox(bytes);
        List<String> warnings = new ArrayList<>();

        List<Skill> activeSkills = skillRepository.findByIsActiveTrue();
        List<Location> activeLocations = locationRepository.findByIsActiveTrue();

        boolean usableText = isUsableText(extractedText);

        RawExtractedResume raw;
        if (usableText) {
            raw = llmResumeExtractor.extractFromText(extractedText)
                    .orElseGet(() -> parseHeuristically(extractedText, activeSkills, activeLocations));
        } else {
            Optional<RawExtractedResume> visionResult = llmResumeExtractor.extractFromPdfBytes(bytes);
            if (visionResult.isPresent()) {
                raw = visionResult.get();
            } else {
                warnings.add("No selectable text found in this PDF. You can fill in your details manually.");
                return new ParsedResumeResponse(
                        "NONE",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        warnings
                );
            }
        }

        // Reconcile extracted skill names with DB master skills table
        SkillMatchResult skillMatch = matchSkillsToMasterTable(raw.skills(), activeSkills);
        if (usableText && "HEURISTIC_FALLBACK".equals(raw.parserUsed())) {
            // Also scan full text for any DB skills that weren't inside a dedicated Skills header
            skillMatch = mergeSkillsFromFullText(extractedText, activeSkills, skillMatch);
        }

        if (!skillMatch.unmatched().isEmpty()) {
            warnings.add("Some skills from your resume are not yet in our catalog and were skipped.");
        }

        return new ParsedResumeResponse(
                raw.parserUsed(),
                truncate(raw.headline(), 220),
                truncate(raw.bio(), 2000),
                truncate(raw.location(), 150),
                skillMatch.matched(),
                skillMatch.unmatched(),
                raw.educations(),
                raw.experiences(),
                warnings
        );
    }

    private byte[] readAndValidatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a non-empty PDF resume.");
        }
        long maxBytes = appProperties.getStorage().getMaxFileSizeBytes();
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException("Resume file size exceeds the 5 MB limit.");
        }
        try {
            byte[] bytes = file.getBytes();
            if (!hasPdfMagicBytes(bytes)) {
                throw new IllegalArgumentException("Only valid PDF files are supported for resume parsing.");
            }
            return bytes;
        } catch (IOException ex) {
            throw new IllegalArgumentException("Could not read the uploaded PDF file.");
        }
    }

    private boolean hasPdfMagicBytes(byte[] bytes) {
        if (bytes.length < PDF_MAGIC.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC.length; i++) {
            if (bytes[i] != PDF_MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private String extractTextWithPdfBox(byte[] bytes) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) {
                throw new IllegalArgumentException("Encrypted PDFs cannot be parsed. Please upload an unlocked PDF.");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(document);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException ex) {
            log.warn("Failed to parse PDF with PDFBox: {}", ex.getMessage());
            throw new IllegalArgumentException("Could not read this PDF. It may be corrupted or unsupported.");
        }
    }

    private boolean isUsableText(String text) {
        if (text == null) return false;
        String stripped = text.trim();
        if (stripped.length() < MIN_USABLE_TEXT_LENGTH) return false;
        long alnum = stripped.chars().filter(Character::isLetterOrDigit).count();
        double ratio = (double) alnum / stripped.length();
        return ratio >= 0.35;
    }

    private RawExtractedResume parseHeuristically(
            String text,
            List<Skill> activeSkills,
            List<Location> activeLocations
    ) {
        List<String> lines = Arrays.stream(text.split("\\R"))
                .map(String::trim)
                .filter(l -> !l.isEmpty())
                .toList();

        Map<String, List<String>> sections = splitIntoSections(lines);

        String headline = extractHeadline(lines);
        String location = extractLocation(text, activeLocations);
        String bio = extractBio(sections.getOrDefault("summary", List.of()));
        List<String> skillCandidates = extractSkillCandidates(sections.getOrDefault("skills", List.of()));
        List<ParsedEducation> educations = extractEducations(sections.getOrDefault("education", List.of()));
        List<ParsedExperience> experiences = extractExperiences(sections.getOrDefault("experience", List.of()));

        return new RawExtractedResume(
                "HEURISTIC_FALLBACK",
                headline,
                bio,
                location,
                skillCandidates,
                educations,
                experiences
        );
    }

    private Map<String, List<String>> splitIntoSections(List<String> lines) {
        Map<String, List<String>> sections = new HashMap<>();
        String current = "header";
        for (String line : lines) {
            String heading = detectHeading(line);
            if (heading != null) {
                current = heading;
                sections.putIfAbsent(current, new ArrayList<>());
                continue;
            }
            sections.computeIfAbsent(current, k -> new ArrayList<>()).add(line);
        }
        return sections;
    }

    private String detectHeading(String line) {
        if (line.length() > 45 || line.contains(",") || line.contains(".")) return null;
        String normalized = line.toLowerCase(Locale.ROOT)
                .replaceAll("^[^a-z]+", "")
                .replaceAll("[^a-z\\s&]+$", "")
                .replaceAll("\\s+", " ")
                .trim();
        if (normalized.isEmpty() || normalized.split("\\s+").length > 4) return null;

        if (normalized.matches(".*\\b(summary|about me|objective|about|profile)\\b.*")) {
            return "summary";
        }
        if (normalized.matches(".*\\b(skills|skillset|tech stack|technologies)\\b.*")) {
            return "skills";
        }
        if (normalized.matches(".*\\b(experience|experiences|employment|work history|career history|internship|internships)\\b.*")) {
            return "experience";
        }
        if (normalized.matches(".*\\b(education|academics|academic background|qualifications)\\b.*")) {
            return "education";
        }
        if (normalized.matches(".*\\b(projects|certifications|achievements|awards|languages|publications|volunteer|hobbies|interests)\\b.*")) {
            return "other";
        }
        return null;
    }

    private String extractHeadline(List<String> lines) {
        int limit = Math.min(lines.size(), 8);
        for (int i = 0; i < limit; i++) {
            String line = lines.get(i);
            if (line.contains("@") || line.matches(".*\\d{7,}.*") || line.length() > 100) {
                continue;
            }
            if (HEADLINE_KEYWORDS.matcher(line).find()) {
                return line;
            }
        }
        return null;
    }

    private String extractLocation(String text, List<Location> activeLocations) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (Location loc : activeLocations) {
            String display = loc.getDisplayName();
            if (display != null && !display.isBlank()
                    && !display.equalsIgnoreCase("remote")
                    && lower.contains(display.toLowerCase(Locale.ROOT))) {
                return display;
            }
            // Also check city portion before comma
            if (display != null && display.contains(",")) {
                String city = display.split(",")[0].trim();
                if (city.length() >= 4 && containsWord(lower, city.toLowerCase(Locale.ROOT))) {
                    return display;
                }
            }
        }
        Matcher matcher = CITY_STATE_PATTERN.matcher(text.length() > 600 ? text.substring(0, 600) : text);
        if (matcher.find()) {
            return matcher.group(1) + ", " + matcher.group(2);
        }
        return null;
    }

    private String extractBio(List<String> summaryLines) {
        if (summaryLines.isEmpty()) return null;
        String joined = String.join(" ", summaryLines).replaceAll("\\s+", " ").trim();
        return truncate(joined, 600);
    }

    private List<String> extractSkillCandidates(List<String> skillLines) {
        List<String> candidates = new ArrayList<>();
        for (String line : skillLines) {
            String cleaned = line.replaceFirst("^[^:]+:\\s*", "");
            String[] tokens = cleaned.split("[,;|•·/]");
            for (String token : tokens) {
                String t = token.replaceAll("^[•\\-*]+\\s*", "").trim();
                if (t.length() >= 2 && t.length() <= 35) {
                    candidates.add(t);
                }
            }
        }
        return candidates;
    }

    private List<ParsedEducation> extractEducations(List<String> eduLines) {
        List<ParsedEducation> results = new ArrayList<>();
        for (int i = 0; i < eduLines.size(); i++) {
            String line = eduLines.get(i);
            Matcher degreeMatcher = DEGREE_PATTERN.matcher(line);
            if (!degreeMatcher.find()) continue;

            String degree = degreeMatcher.group(1);
            String yearLine = line + (i + 1 < eduLines.size() ? " " + eduLines.get(i + 1) : "");
            Matcher yearMatcher = YEAR_RANGE_PATTERN.matcher(yearLine);

            String startYear = null;
            String endYear = null;
            boolean isOngoing = false;
            if (yearMatcher.find()) {
                startYear = yearMatcher.group(1);
                String endToken = yearMatcher.group(2);
                if (isCurrentToken(endToken)) {
                    isOngoing = true;
                } else {
                    endYear = endToken;
                }
            }

            String institution = (i > 0 && !DEGREE_PATTERN.matcher(eduLines.get(i - 1)).find())
                    ? eduLines.get(i - 1)
                    : line.replace(degree, "").replaceAll("[-–—|,]+", " ").trim();
            if (institution.isBlank()) {
                institution = line;
            }

            results.add(new ParsedEducation(
                    truncate(institution, 200),
                    truncate(degree, 120),
                    null,
                    startYear,
                    endYear,
                    isOngoing,
                    null,
                    null
            ));
            if (results.size() >= 4) break;
        }
        return results;
    }

    private List<ParsedExperience> extractExperiences(List<String> expLines) {
        List<ParsedExperience> results = new ArrayList<>();
        for (int i = 0; i < expLines.size(); i++) {
            String line = expLines.get(i);
            Matcher yearMatcher = YEAR_RANGE_PATTERN.matcher(line);
            if (!yearMatcher.find()) continue;

            String startYear = yearMatcher.group(1);
            String endToken = yearMatcher.group(2);
            boolean isCurrent = isCurrentToken(endToken);
            String endYear = isCurrent ? null : endToken;

            String context = line.replace(yearMatcher.group(0), "")
                    .replaceAll("[()]+", " ")
                    .replaceAll("^[|\\-–—•·,\\s]+|[|\\-–—•·,\\s]+$", "")
                    .replaceAll("\\s+", " ")
                    .trim();
            if (context.isBlank() && i > 0) {
                context = findPreviousHeaderLine(expLines, i);
            }

            String title = context;
            String company = null;
            if (context.contains(" at ")) {
                String[] parts = context.split(" at ", 2);
                title = parts[0].trim();
                company = parts[1].trim();
            } else if (context.matches(".*\\s+[-–—|•·]\\s+.*")) {
                String[] parts = context.split("\\s+[-–—|•·]\\s+", 2);
                title = parts[0].trim();
                company = parts[1].trim();
            } else if (context.contains(",")) {
                String[] parts = context.split(",", 2);
                title = parts[0].trim();
                company = parts[1].trim();
            } else {
                String prev = findPreviousHeaderLine(expLines, i);
                if (!prev.isBlank() && prev.length() < 80) {
                    company = prev;
                }
            }

            if (title.isBlank()) continue;
            if (company == null || company.isBlank()) {
                company = "Company";
            }

            results.add(new ParsedExperience(
                    truncate(company, 200),
                    truncate(title, 150),
                    startYear,
                    endYear,
                    isCurrent,
                    null
            ));
            if (results.size() >= 5) break;
        }
        return results;
    }

    private SkillMatchResult matchSkillsToMasterTable(List<String> candidates, List<Skill> activeSkills) {
        Map<String, Skill> byNormalizedName = new HashMap<>();
        for (Skill skill : activeSkills) {
            if (skill.getName() != null) {
                byNormalizedName.put(normalizeSkill(skill.getName()), skill);
            }
        }

        Map<Long, SkillResponse> matched = new LinkedHashMap<>();
        List<String> unmatched = new ArrayList<>();
        Set<String> seenUnmatched = new HashSet<>();

        for (String candidate : candidates) {
            if (candidate == null || candidate.isBlank()) continue;
            String key = normalizeSkill(candidate);
            Skill hit = byNormalizedName.get(key);
            if (hit != null) {
                matched.putIfAbsent(hit.getId(), new SkillResponse(hit.getId(), hit.getName(), hit.getCategory()));
            } else if (unmatched.size() < MAX_UNMATCHED_SKILLS && seenUnmatched.add(key)) {
                unmatched.add(candidate.trim());
            }
        }

        return new SkillMatchResult(new ArrayList<>(matched.values()), unmatched);
    }

    private SkillMatchResult mergeSkillsFromFullText(
            String fullText,
            List<Skill> activeSkills,
            SkillMatchResult existing
    ) {
        String lower = fullText.toLowerCase(Locale.ROOT);
        Map<Long, SkillResponse> matched = new LinkedHashMap<>();
        for (SkillResponse s : existing.matched()) {
            matched.put(s.id(), s);
        }
        for (Skill skill : activeSkills) {
            if (skill.getName() == null || skill.getName().isBlank()) continue;
            if (!matched.containsKey(skill.getId()) && containsWord(lower, skill.getName().toLowerCase(Locale.ROOT))) {
                matched.put(skill.getId(), new SkillResponse(skill.getId(), skill.getName(), skill.getCategory()));
            }
        }
        return new SkillMatchResult(new ArrayList<>(matched.values()), existing.unmatched());
    }

    private boolean containsWord(String text, String term) {
        if (term.isBlank()) return false;
        Pattern p = Pattern.compile("(?<![a-zA-Z0-9])" + Pattern.quote(term) + "(?![a-zA-Z0-9])", Pattern.CASE_INSENSITIVE);
        return p.matcher(text).find();
    }

    private String normalizeSkill(String s) {
        return s.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    private String findPreviousHeaderLine(List<String> lines, int currentIndex) {
        for (int j = currentIndex - 1; j >= 0 && j >= currentIndex - 2; j--) {
            String candidate = lines.get(j).trim();
            if (candidate.isEmpty()) continue;
            if (candidate.startsWith("•") || candidate.startsWith("-") || candidate.startsWith("*")) continue;
            if (YEAR_RANGE_PATTERN.matcher(candidate).find()) continue;
            return candidate;
        }
        return "";
    }

    private boolean isCurrentToken(String token) {
        String lower = token.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
        return lower.equals("present") || lower.equals("current") || lower.equals("ongoing") || lower.equals("till date");
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        String trimmed = s.trim();
        if (trimmed.isEmpty()) return null;
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max).trim();
    }

    private record SkillMatchResult(List<SkillResponse> matched, List<String> unmatched) {}
}
