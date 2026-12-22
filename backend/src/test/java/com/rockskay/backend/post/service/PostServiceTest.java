package com.rockskay.backend.post.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.connection.repository.ConnectionRepository;
import com.rockskay.backend.post.constants.PostVisibility;
import com.rockskay.backend.post.dto.CreateCommentRequest;
import com.rockskay.backend.post.dto.PostCommentResponse;
import com.rockskay.backend.post.dto.PostResponse;
import com.rockskay.backend.post.entity.Post;
import com.rockskay.backend.post.entity.PostComment;
import com.rockskay.backend.post.mapper.PostMapper;
import com.rockskay.backend.post.repository.PostCommentRepository;
import com.rockskay.backend.post.repository.PostLikeRepository;
import com.rockskay.backend.post.repository.PostRepository;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock private PostRepository postRepository;
    @Mock private PostLikeRepository postLikeRepository;
    @Mock private PostCommentRepository postCommentRepository;
    @Mock private ConnectionRepository connectionRepository;
    @Mock private UserService userService;

    private PostService postService;

    private UUID authorId;
    private UUID otherUserId;
    private UUID postId;
    private User author;
    private User otherUser;

    @BeforeEach
    void setUp() {
        postService = new PostService(
                postRepository,
                postLikeRepository,
                postCommentRepository,
                connectionRepository,
                userService,
                new PostMapper()
        );

        authorId = UUID.randomUUID();
        otherUserId = UUID.randomUUID();
        postId = UUID.randomUUID();

        author = User.builder().id(authorId).firstName("Alice").lastName("A").email("a@ex.com").passwordHash("h").build();
        otherUser = User.builder().id(otherUserId).firstName("Bob").lastName("B").email("b@ex.com").passwordHash("h").build();
    }

    @Test
    void getPost_enforcesConnectionsOnlyVisibility() {
        Post connectionsPost = Post.builder()
                .id(postId)
                .author(author)
                .content("Connections update")
                .visibility(PostVisibility.CONNECTIONS_ONLY)
                .build();

        when(postRepository.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(connectionsPost));
        when(connectionRepository.areConnected(otherUserId, authorId)).thenReturn(false);

        assertThrows(ForbiddenException.class, () -> postService.getPost(otherUserId, postId));

        when(connectionRepository.areConnected(otherUserId, authorId)).thenReturn(true);
        when(postLikeRepository.existsById_PostIdAndId_UserId(postId, otherUserId)).thenReturn(false);

        PostResponse response = postService.getPost(otherUserId, postId);
        assertEquals("Connections update", response.content());
    }

    @Test
    void likeAndAddComment_updateCounters() {
        Post post = Post.builder()
                .id(postId)
                .author(author)
                .content("Hello RockSkay")
                .visibility(PostVisibility.PUBLIC)
                .likesCount(0)
                .commentsCount(0)
                .build();

        when(postRepository.findByIdAndDeletedAtIsNull(postId)).thenReturn(Optional.of(post));
        when(postLikeRepository.existsById_PostIdAndId_UserId(postId, otherUserId)).thenReturn(false);
        when(userService.findEntityById(otherUserId)).thenReturn(otherUser);
        when(postRepository.save(any(Post.class))).thenAnswer(inv -> inv.getArgument(0));
        when(postCommentRepository.save(any(PostComment.class))).thenAnswer(inv -> {
            PostComment c = inv.getArgument(0);
            c.setId(UUID.randomUUID());
            return c;
        });

        PostResponse liked = postService.likePost(otherUserId, postId);
        assertEquals(1, liked.likesCount());
        assertTrue(liked.likedByMe());

        PostCommentResponse comment = postService.addComment(otherUserId, postId, new CreateCommentRequest("Great post!"));
        assertEquals("Great post!", comment.content());
        assertEquals(1, post.getCommentsCount());
    }
}
