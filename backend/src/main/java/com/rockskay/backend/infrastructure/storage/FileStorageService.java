package com.rockskay.backend.infrastructure.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Storage abstraction for uploaded files (e.g., resumes).
 * Currently backed by {@link LocalFileStorageService}; can be swapped
 * for an S3 / MinIO implementation without changing callers.
 */
public interface FileStorageService {

    /**
     * Validates and stores the uploaded PDF file, returning its opaque storage key.
     */
    String storePdf(MultipartFile file);

    /**
     * Loads a previously stored file as a readable resource.
     */
    Resource loadAsResource(String storageKey);

    /**
     * Deletes a stored file if present.
     */
    void delete(String storageKey);
}
