package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {
    Optional<Profile> findByUser_IdAndDeletedAtIsNull(UUID userId);
    Optional<Profile> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByUser_IdAndDeletedAtIsNull(UUID userId);
}
