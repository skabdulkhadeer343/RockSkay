package com.rockskay.backend.post.repository;

import com.rockskay.backend.post.constants.PostVisibility;
import com.rockskay.backend.post.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

    Optional<Post> findByIdAndDeletedAtIsNull(UUID id);

    @Query("""
            SELECT p FROM Post p
            WHERE p.deletedAt IS NULL
              AND (
                   p.visibility = com.rockskay.backend.post.constants.PostVisibility.PUBLIC
                   OR p.author.id = :viewerId
                   OR EXISTS (
                       SELECT 1 FROM Connection c
                       WHERE c.deletedAt IS NULL
                         AND c.status = com.rockskay.backend.connection.constants.ConnectionStatus.ACCEPTED
                         AND ((c.requester.id = :viewerId AND c.recipient.id = p.author.id)
                           OR (c.recipient.id = :viewerId AND c.requester.id = p.author.id))
                   )
              )
            ORDER BY p.createdAt DESC
            """)
    Page<Post> findFeedForUser(@Param("viewerId") UUID viewerId, Pageable pageable);

    Page<Post> findByAuthor_IdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID authorId, Pageable pageable);

    Page<Post> findByAuthor_IdAndVisibilityAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID authorId,
            PostVisibility visibility,
            Pageable pageable
    );
}
