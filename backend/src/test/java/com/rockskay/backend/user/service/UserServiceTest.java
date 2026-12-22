package com.rockskay.backend.user.service;

import com.rockskay.backend.auth.dto.RegisterRequest;
import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.user.constants.UserRole;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.mapper.UserMapper;
import com.rockskay.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void createUser_rejectsSelfRegistrationAsAdmin() {
        RegisterRequest request = new RegisterRequest(
                "Alice",
                "Admin",
                "alice@example.com",
                "StrongPass123",
                UserRole.ROLE_ADMIN
        );

        when(passwordEncoder.encode("StrongPass123")).thenReturn("hashed");

        assertThrows(ForbiddenException.class, () -> userService.createUser(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_assignsUserAndRecruiterRolesWhenRequested() {
        RegisterRequest request = new RegisterRequest(
                "Bob",
                "Recruiter",
                "Bob@Example.com",
                "StrongPass123",
                UserRole.ROLE_RECRUITER
        );

        when(passwordEncoder.encode("StrongPass123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = userService.createUser(request);

        assertEquals("bob@example.com", created.getEmail());
        assertTrue(created.getRoles().contains(UserRole.ROLE_USER));
        assertTrue(created.getRoles().contains(UserRole.ROLE_RECRUITER));
        assertFalse(created.getRoles().contains(UserRole.ROLE_ADMIN));
    }

    @Test
    void recordFailedLogin_locksAccountAfterMaxAttemptsAndResetsAfterExpiry() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .firstName("Alice")
                .lastName("User")
                .email("alice@example.com")
                .passwordHash("hashed")
                .failedAttempts(4)
                .build();

        when(userRepository.findByIdAndDeletedAtIsNull(userId)).thenReturn(Optional.of(user));

        userService.recordFailedLogin(userId, 5, Duration.ofMinutes(15));
        assertEquals(5, user.getFailedAttempts());
        assertNotNull(user.getLockedUntil());
        assertTrue(user.getLockedUntil().isAfter(Instant.now()));

        user.setLockedUntil(Instant.now().minus(Duration.ofMinutes(1)));
        userService.recordFailedLogin(userId, 5, Duration.ofMinutes(15));
        assertEquals(1, user.getFailedAttempts());
        assertNull(user.getLockedUntil());
    }
}
