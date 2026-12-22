package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Education;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EducationRepository extends JpaRepository<Education, UUID> {
    List<Education> findByProfile_IdAndDeletedAtIsNull(UUID profileId);
    Optional<Education> findByIdAndProfile_IdAndDeletedAtIsNull(UUID id, UUID profileId);
}
