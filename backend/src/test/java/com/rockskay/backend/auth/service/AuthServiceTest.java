package com.rockskay.backend.auth.service;

import com.rockskay.backend.auth.dto.LoginRequest;
import com.rockskay.backend.auth.dto.PasswordResetVerifyRequest;
import com.rockskay.backend.auth.dto.RefreshTokenRequest;
import com.rockskay.backend.auth.dto.RegisterRequest;
import com.rockskay.backend.auth.dto.RegisterResponse;
import com.rockskay.backend.auth.entity.RefreshToken;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.infrastructure.security.jwt.JwtService;
import com.rockskay.backend.otp.constants.OtpChannel;
import com.rockskay.backend.otp.constants.OtpPurpose;
import com.rockskay.backend.otp.dto.OtpVerifyRequest;
import com.rockskay.backend.otp.service.OtpService;
import com.rockskay.backend.profile.service.ProfileService;
import com.rockskay.backend.user.constants.UserRole;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.mapper.UserMapper;
import com.rockskay.backend.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserService userService;
    @Mock private UserDetailsService userDetailsService;
    @Mock private JwtService jwtService;
    @Mock private AppProperties appProperties;
    @Mock private UserMapper userMapper;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private OtpService otpService;
    @Mock private ProfileService profileService;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_createsUserAndSeedsProfile() {
        RegisterRequest request = new RegisterRequest(
                "Jane",
                "Doe",
                "Jane@Example.com",
                "StrongPass123",
                UserRole.ROLE_USER
        );
        UUID userId = UUID.randomUUID();
        User savedUser = User.builder()
                .id(userId)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .passwordHash("hashed")
                .build();

        when(userService.existsByEmail("jane@example.com")).thenReturn(false);
        when(userService.createUser(request)).thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(userId, response.userId());
        assertEquals("jane@example.com", response.email());
        verify(profileService).createProfile(savedUser);
    }

    @Test
    void register_throwsDuplicateResourceWhenEmailExists() {
        RegisterRequest request = new RegisterRequest(
                "Jane",
                "Doe",
                "jane@example.com",
                "StrongPass123",
                UserRole.ROLE_USER
        );

        when(userService.existsByEmail("jane@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
        verify(userService, never()).createUser(any());
        verify(profileService, never()).createProfile(any());
    }

    @Test
    void logout_revokesValidatedRefreshToken() {
        RefreshToken token = RefreshToken.builder().token("hashed").revoked(false).build();
        when(refreshTokenService.validateRefreshToken("raw-token")).thenReturn(token);

        authService.logout(new RefreshTokenRequest("raw-token"));

        verify(refreshTokenService).revoke(token);
    }

    @Test
    void verifyPasswordReset_verifiesOtpUpdatesPasswordAndRevokesTokens() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .passwordHash("oldHash")
                .build();

        when(userService.findByEmail("jane@example.com")).thenReturn(user);

        authService.verifyPasswordReset(new PasswordResetVerifyRequest("Jane@Example.com", "123456", "NewStrongPass123"));

        verify(otpService).verifyOtp(new OtpVerifyRequest(
                "jane@example.com",
                OtpPurpose.PASSWORD_RESET,
                OtpChannel.EMAIL,
                "123456"
        ));
        verify(userService).updatePassword(user, "NewStrongPass123");
        verify(refreshTokenService).revokeAllByUserId(userId);
    }

    @Test
    void verifyAccountDeletion_verifiesOtpRevokesTokensAndSoftDeletesProfileAndUser() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .passwordHash("hash")
                .build();

        when(userService.findEntityById(userId)).thenReturn(user);

        authService.verifyAccountDeletion(userId, "654321");

        verify(otpService).verifyOtp(new OtpVerifyRequest(
                userId.toString(),
                OtpPurpose.ACCOUNT_DELETION,
                OtpChannel.EMAIL,
                "654321"
        ));
        verify(refreshTokenService).revokeAllByUserId(userId);
        verify(profileService).softDeleteByUserId(userId);
        verify(userService).softDeleteUser(user, userId);
    }

    @Test
    void login_recordsFailedAttemptOnBadCredentials() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .passwordHash("hash")
                .verified(true)
                .build();

        AppProperties.LoginLockout lockout = new AppProperties.LoginLockout();
        lockout.setMaxFailedAttempts(5);
        lockout.setLockDuration(Duration.ofMinutes(15));

        when(userService.findByEmail("jane@example.com")).thenReturn(user);
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));
        when(appProperties.getLoginLockout()).thenReturn(lockout);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("jane@example.com", "wrong")));

        verify(userService).recordFailedLogin(userId, 5, Duration.ofMinutes(15));
    }
}
