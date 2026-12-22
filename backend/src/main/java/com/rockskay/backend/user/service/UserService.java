package com.rockskay.backend.user.service;

import com.rockskay.backend.auth.dto.RegisterRequest;
import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.common.util.EmailUtil;
import com.rockskay.backend.user.constants.UserRole;
import com.rockskay.backend.user.dto.UserDto;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.mapper.UserMapper;
import com.rockskay.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public boolean existsByEmail(String email) {

        return userRepository.existsByEmailAndDeletedAtIsNull(
                EmailUtil.normalize(email)
        );
    }

    public User createUser(RegisterRequest request) {

        User user = User.builder()
                .firstName(request.firstName())
                .lastName(request.lastName())
                .email(EmailUtil.normalize(request.email()))
                .passwordHash(passwordEncoder.encode(request.password()))
                .build();

        user.addRole(UserRole.ROLE_USER);

        UserRole requestedRoleEnum = request.role();
        if (requestedRoleEnum != null) {
            if (requestedRoleEnum == UserRole.ROLE_ADMIN) {
                throw new ForbiddenException("Cannot self-register with admin role.");
            }
            if (requestedRoleEnum == UserRole.ROLE_RECRUITER) {
                user.addRole(UserRole.ROLE_RECRUITER);
            }
        }

        return userRepository.save(user);
    }

    public User findByEmail(String email) {

        return userRepository.findByEmailAndDeletedAtIsNull(
                        EmailUtil.normalize(email)
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found."
                        ));
    }

    public User findEntityById(UUID id) {
        return userRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found."
                        ));
    }

    public UserDto findById(UUID id) {
        return userMapper.toDto(findEntityById(id));
    }

    public void verifyUser(String email) {

        User user = findByEmail(email);

        user.setVerified(true);

        userRepository.save(user);
    }

    public void updateLastLogin(User user) {
        user.setLastLoginAt(Instant.now());
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedLogin(UUID userId, int maxAttempts, Duration lockDuration) {
        userRepository.findByIdAndDeletedAtIsNull(userId).ifPresent(user -> {
            Instant now = Instant.now();
            if (user.getLockedUntil() != null && user.getLockedUntil().isBefore(now)) {
                user.setFailedAttempts(0);
                user.setLockedUntil(null);
            }

            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= maxAttempts) {
                user.setLockedUntil(now.plus(lockDuration));
            }
            userRepository.save(user);
        });
    }

    public void updatePassword(User user, String newPassword) {
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }

    public void softDeleteUser(User user, UUID actorUserId) {
        user.softDelete(actorUserId);
        userRepository.save(user);
    }
}