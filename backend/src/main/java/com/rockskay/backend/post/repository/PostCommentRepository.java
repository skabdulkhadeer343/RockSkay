package com.rockskay.backend.post.repository;

import com.rockskay.backend.post.entity.PostComment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PostCommentRepository extends JpaRepository<PostComment, UUID> {

    Optional<PostComment> findByIdAndDeletedAtIsNull(UUID id);

    Page<PostComment> findByPost_IdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID postId, Pageable pageable);
}
