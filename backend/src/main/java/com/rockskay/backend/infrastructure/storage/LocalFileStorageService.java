package com.rockskay.backend.infrastructure.storage;

import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.infrastructure.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocalFileStorageService implements FileStorageService {

    private static final byte[] PDF_MAGIC_BYTES = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}; // %PDF-

    private final AppProperties appProperties;

    @Override
    public String storePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Resume file is required and cannot be empty.");
        }

        long maxBytes = appProperties.getStorage().getMaxFileSizeBytes();
        if (file.getSize() > maxBytes) {
            throw new IllegalArgumentException("Resume file exceeds maximum allowed size of " + (maxBytes / (1024 * 1024)) + " MB.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF resume files (.pdf) are allowed.");
        }

        String contentType = file.getContentType();
        if (contentType != null
                && !contentType.equalsIgnoreCase("application/pdf")
                && !contentType.equalsIgnoreCase("application/octet-stream")) {
            throw new IllegalArgumentException("Invalid content type. Only application/pdf is allowed.");
        }

        validatePdfMagicBytes(file);

        String storageKey = UUID.randomUUID() + ".pdf";
        Path rootDir = resolveRootDir();
        Path targetPath = resolveSafePath(rootDir, storageKey);

        try {
            Files.createDirectories(rootDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return storageKey;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store resume file.", e);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        Path rootDir = resolveRootDir();
        Path filePath = resolveSafePath(rootDir, storageKey);

        if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
            throw new ResourceNotFoundException("Resume file not found.");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume file not found.");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Invalid resume file path.", e);
        }
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        Path rootDir = resolveRootDir();
        Path filePath = resolveSafePath(rootDir, storageKey);
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to delete resume file.", e);
        }
    }

    private void validatePdfMagicBytes(MultipartFile file) {
        byte[] header = new byte[PDF_MAGIC_BYTES.length];
        try (InputStream in = file.getInputStream()) {
            int bytesRead = in.readNBytes(header, 0, header.length);
            if (bytesRead < PDF_MAGIC_BYTES.length || !Arrays.equals(header, PDF_MAGIC_BYTES)) {
                throw new IllegalArgumentException("Uploaded file is not a valid PDF document.");
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to validate uploaded PDF file.", e);
        }
    }

    private Path resolveRootDir() {
        return Paths.get(appProperties.getStorage().getLocalDir()).toAbsolutePath().normalize();
    }

    private Path resolveSafePath(Path rootDir, String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("Invalid storage key.");
        }
        Path resolved = rootDir.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new IllegalArgumentException("Invalid file path.");
        }
        return resolved;
    }
}
