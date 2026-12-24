package com.rockskay.backend.profile.service;

import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.profile.dto.ParsedResumeResponse;
import com.rockskay.backend.profile.entity.Location;
import com.rockskay.backend.profile.entity.Skill;
import com.rockskay.backend.profile.repository.LocationRepository;
import com.rockskay.backend.profile.repository.SkillRepository;
import com.rockskay.backend.profile.service.LlmResumeExtractor.RawExtractedResume;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResumeParserServiceTest {

    @Mock private SkillRepository skillRepository;
    @Mock private LocationRepository locationRepository;
    @Mock private LlmResumeExtractor llmResumeExtractor;

    private ResumeParserService parserService;

    @BeforeEach
    void setUp() {
        parserService = new ResumeParserService(
                skillRepository,
                locationRepository,
                llmResumeExtractor,
                new AppProperties()
        );
    }

    @Test
    void parseResume_fallsBackToHeuristicsAndMatchesMasterSkills() throws IOException {
        byte[] pdfBytes = createPdf(List.of(
                "Shaik Abdul Khadeer",
                "Full Stack Java Developer",
                "Hyderabad, India",
                "Summary",
                "Passionate backend engineer building Spring Boot and React platforms.",
                "Skills",
                "Java, Spring Boot, React, UnknownSkillXYZ",
                "Experience",
                "Software Engineer - Acme Corp 2023 - Present",
                "Education",
                "IIIT Hyderabad",
                "B.Tech Computer Science 2020 - 2024"
        ));

        when(skillRepository.findByIsActiveTrue()).thenReturn(List.of(
                Skill.builder().id(1L).name("Java").category("Language").isActive(true).build(),
                Skill.builder().id(2L).name("Spring Boot").category("Framework").isActive(true).build(),
                Skill.builder().id(3L).name("React").category("Frontend").isActive(true).build()
        ));
        when(locationRepository.findByIsActiveTrue()).thenReturn(List.of(
                Location.builder().id(10L).displayName("Hyderabad, India").isActive(true).build()
        ));
        when(llmResumeExtractor.extractFromText(any())).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", pdfBytes
        );

        ParsedResumeResponse response = parserService.parseResume(file);

        assertEquals("HEURISTIC_FALLBACK", response.parserUsed());
        assertEquals("Full Stack Java Developer", response.suggestedHeadline());
        assertEquals("Hyderabad, India", response.suggestedLocation());
        assertNotNull(response.suggestedBio());
        assertEquals(3, response.matchedSkills().size());
        assertTrue(response.unmatchedSkills().contains("UnknownSkillXYZ"));
        assertFalse(response.educations().isEmpty());
        assertFalse(response.experiences().isEmpty());
    }

    @Test
    void parseResume_usesLlmResultWhenAvailable() throws IOException {
        byte[] pdfBytes = createPdf(List.of(
                "Jane Doe",
                "Senior Backend Engineer with 5 years of experience in distributed systems."
        ));

        when(skillRepository.findByIsActiveTrue()).thenReturn(List.of(
                Skill.builder().id(1L).name("Java").category("Language").isActive(true).build()
        ));
        when(locationRepository.findByIsActiveTrue()).thenReturn(List.of());
        when(llmResumeExtractor.extractFromText(any())).thenReturn(Optional.of(
                new RawExtractedResume(
                        "GEMINI_TEXT",
                        "Senior Backend Engineer",
                        "Builds distributed systems in Java.",
                        "Bengaluru, India",
                        List.of("Java", "Kubernetes"),
                        List.of(),
                        List.of()
                )
        ));

        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", pdfBytes
        );

        ParsedResumeResponse response = parserService.parseResume(file);

        assertEquals("GEMINI_TEXT", response.parserUsed());
        assertEquals("Senior Backend Engineer", response.suggestedHeadline());
        assertEquals("Bengaluru, India", response.suggestedLocation());
        assertEquals(1, response.matchedSkills().size());
        assertEquals("Java", response.matchedSkills().get(0).name());
        assertTrue(response.unmatchedSkills().contains("Kubernetes"));
    }

    @Test
    void parseResume_blankPdfReturnsFriendlyWarningWhenVisionUnavailable() throws IOException {
        byte[] blankPdf = createPdf(List.of());
        when(skillRepository.findByIsActiveTrue()).thenReturn(List.of());
        when(locationRepository.findByIsActiveTrue()).thenReturn(List.of());
        when(llmResumeExtractor.extractFromPdfBytes(any())).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile(
                "file", "scan.pdf", "application/pdf", blankPdf
        );

        ParsedResumeResponse response = parserService.parseResume(file);

        assertEquals("NONE", response.parserUsed());
        assertFalse(response.warnings().isEmpty());
        assertTrue(response.warnings().get(0).contains("No selectable text"));
    }

    @Test
    void parseResume_rejectsNonPdfFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.txt", "text/plain", "not a pdf".getBytes()
        );

        assertThrows(IllegalArgumentException.class, () -> parserService.parseResume(file));
    }

    @Test
    void parseResume_handlesMonthYearRangesAndFlexibleExperienceHeadings() throws IOException {
        byte[] pdfBytes = createPdf(List.of(
                "Alex Rivera",
                "Software Engineer",
                "Work History",
                "Backend Developer | CloudNine Labs | Jan 2022 - Dec 2024",
                "Senior Developer",
                "RockSkay Inc.  May 2025 - Present"
        ));

        when(skillRepository.findByIsActiveTrue()).thenReturn(List.of());
        when(locationRepository.findByIsActiveTrue()).thenReturn(List.of());
        when(llmResumeExtractor.extractFromText(any())).thenReturn(Optional.empty());

        MockMultipartFile file = new MockMultipartFile(
                "file", "resume.pdf", "application/pdf", pdfBytes
        );

        ParsedResumeResponse response = parserService.parseResume(file);

        assertEquals(2, response.experiences().size());
        assertEquals("2022", response.experiences().get(0).startYear());
        assertEquals("2024", response.experiences().get(0).endYear());
        assertFalse(response.experiences().get(0).isCurrent());
        assertEquals("Backend Developer", response.experiences().get(0).jobTitle());
        assertEquals("CloudNine Labs", response.experiences().get(0).companyName());
        assertEquals("2025", response.experiences().get(1).startYear());
        assertTrue(response.experiences().get(1).isCurrent());
    }

    private byte[] createPdf(List<String> lines) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            if (!lines.isEmpty()) {
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                    cs.beginText();
                    cs.newLineAtOffset(50, 740);
                    for (String line : lines) {
                        cs.showText(line);
                        cs.newLineAtOffset(0, -16);
                    }
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
