package com.rockskay.backend.post.mapper;

import com.rockskay.backend.post.dto.PostCommentResponse;
import com.rockskay.backend.post.dto.PostResponse;
import com.rockskay.backend.post.entity.Post;
import com.rockskay.backend.post.entity.PostComment;
import org.springframework.stereotype.Component;

@Component
public class PostMapper {

    public PostResponse toPostResponse(Post post, boolean likedByMe) {
        return new PostResponse(
                post.getId(),
                post.getAuthor().getId(),
                post.getAuthor().getFirstName(),
                post.getAuthor().getLastName(),
                post.getContent(),
                post.getMediaUrl(),
                post.getVisibility(),
                post.getLikesCount(),
                post.getCommentsCount(),
                likedByMe,
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }

    public PostCommentResponse toCommentResponse(PostComment comment) {
        return new PostCommentResponse(
                comment.getId(),
                comment.getPost().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getFirstName(),
                comment.getAuthor().getLastName(),
                comment.getContent(),
                comment.getCreatedAt()
        );
    }
}
