package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Experience;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExperienceRepository extends JpaRepository<Experience, UUID> {
    List<Experience> findByProfile_IdAndDeletedAtIsNull(UUID profileId);
    Optional<Experience> findByIdAndProfile_IdAndDeletedAtIsNull(UUID id, UUID profileId);
}
