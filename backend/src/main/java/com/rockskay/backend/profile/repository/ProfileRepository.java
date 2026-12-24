package com.rockskay.backend.profile.repository;

import com.rockskay.backend.profile.entity.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {
    Optional<Profile> findByUser_IdAndDeletedAtIsNull(UUID userId);
    Optional<Profile> findByIdAndDeletedAtIsNull(UUID id);
    boolean existsByUser_IdAndDeletedAtIsNull(UUID userId);

    @Query("""
            SELECT p FROM Profile p
            JOIN FETCH p.user u
            WHERE p.deletedAt IS NULL
              AND u.deletedAt IS NULL
              AND u.suspended = false
              AND u.id <> :viewerUserId
              AND NOT EXISTS (
                  SELECT 1 FROM Connection c
                  WHERE c.deletedAt IS NULL
                    AND c.status = com.rockskay.backend.connection.constants.ConnectionStatus.ACCEPTED
                    AND ((c.requester.id = :viewerUserId AND c.recipient.id = u.id)
                      OR (c.recipient.id = :viewerUserId AND c.requester.id = u.id))
              )
              AND (:query = ''
                   OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :query, '%'))
                   OR LOWER(COALESCE(p.headline, '')) LIKE LOWER(CONCAT('%', :query, '%')))
            """)
    Page<Profile> findDiscoverableProfiles(
            @Param("viewerUserId") UUID viewerUserId,
            @Param("query") String query,
            Pageable pageable
    );
}
