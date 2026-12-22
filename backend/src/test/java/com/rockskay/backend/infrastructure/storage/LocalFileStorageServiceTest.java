package com.rockskay.backend.infrastructure.storage;

import com.rockskay.backend.infrastructure.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalFileStorageServiceTest {

    @TempDir
    Path tempDir;

    private LocalFileStorageService storageService;
    private AppProperties appProperties;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getStorage().setLocalDir(tempDir.toString());
        appProperties.getStorage().setMaxFileSizeBytes(1024);
        storageService = new LocalFileStorageService(appProperties);
    }

    @Test
    void storePdf_andLoadAsResource_worksForValidPdf() throws Exception {
        byte[] content = "%PDF-1.7\nHello RockSkay".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "my-resume.pdf", "application/pdf", content
        );

        String key = storageService.storePdf(file);
        assertTrue(key.endsWith(".pdf"));
        assertFalse(key.contains("my-resume"));

        Resource loaded = storageService.loadAsResource(key);
        assertTrue(loaded.exists());
        assertArrayEquals(content, loaded.getContentAsByteArray());

        storageService.delete(key);
        assertFalse(loaded.exists());
    }

    @Test
    void storePdf_rejectsFakePdfAndWrongExtensionAndOversize() {
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not a pdf".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> storageService.storePdf(fakePdf));

        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "resume.txt", "text/plain", "%PDF-1.7".getBytes(StandardCharsets.UTF_8)
        );
        assertThrows(IllegalArgumentException.class, () -> storageService.storePdf(txtFile));

        byte[] tooLarge = new byte[2048];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.UTF_8), 0, tooLarge, 0, 5);
        MockMultipartFile oversize = new MockMultipartFile(
                "file", "big.pdf", "application/pdf", tooLarge
        );
        assertThrows(IllegalArgumentException.class, () -> storageService.storePdf(oversize));
    }

    @Test
    void loadAsResource_blocksPathTraversal() {
        assertThrows(IllegalArgumentException.class, () -> storageService.loadAsResource("../../etc/passwd"));
    }
}
