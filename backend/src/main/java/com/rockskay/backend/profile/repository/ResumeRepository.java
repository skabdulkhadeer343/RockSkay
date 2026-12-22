package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResumeRepository extends JpaRepository<Resume, UUID> {
    Optional<Resume> findByIdAndDeletedAtIsNull(UUID id);
    List<Resume> findByProfile_IdAndDeletedAtIsNull(UUID profileId);
    Optional<Resume> findByIdAndProfile_IdAndDeletedAtIsNull(UUID id, UUID profileId);
}
