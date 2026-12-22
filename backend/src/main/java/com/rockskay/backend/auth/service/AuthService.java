package com.rockskay.backend.auth.service;

import com.rockskay.backend.auth.dto.*;
import com.rockskay.backend.auth.entity.RefreshToken;
import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.common.exception.resource.ResourceAlreadyVerifiedException;
import com.rockskay.backend.common.exception.resource.ResourceNotVerifiedException;
import com.rockskay.backend.common.util.EmailUtil;
import com.rockskay.backend.infrastructure.config.AppProperties;
import com.rockskay.backend.infrastructure.security.jwt.JwtService;
import com.rockskay.backend.otp.constants.OtpChannel;
import com.rockskay.backend.otp.constants.OtpPurpose;
import com.rockskay.backend.otp.dto.OtpSendRequest;
import com.rockskay.backend.otp.dto.OtpVerifyRequest;
import com.rockskay.backend.otp.service.OtpService;
import com.rockskay.backend.profile.service.ProfileService;
import com.rockskay.backend.user.dto.UserDto;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.mapper.UserMapper;
import com.rockskay.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class AuthService {

    private final UserService userService;
    private final UserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final AppProperties appProperties;
    private final UserMapper userMapper;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final OtpService otpService;
    private final ProfileService profileService;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = EmailUtil.normalize(request.email());
        if (userService.existsByEmail(email)) {
            throw new DuplicateResourceException("User already exists with this email");
        }

        User user = userService.createUser(request);
        profileService.createProfile(user);

        return new RegisterResponse(user.getId(), user.getEmail());
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public AuthResponse login(LoginRequest request) {
        String email = EmailUtil.normalize(request.email());
        User user = userService.findByEmail(email);

        if (!user.isVerified()) {
            throw new ResourceNotVerifiedException("Please verify your email before logging in.");
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.password())
            );
        } catch (BadCredentialsException ex) {
            AppProperties.LoginLockout lockout = appProperties.getLoginLockout();
            userService.recordFailedLogin(
                    user.getId(),
                    lockout.getMaxFailedAttempts(),
                    lockout.getLockDuration()
            );
            throw ex;
        }

        userService.updateLastLogin(user);

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshToken = refreshTokenService.createRefreshToken(user);

        return buildAuthResponse(user, accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest refreshTokenRequest) {
        RefreshToken token = refreshTokenService.validateRefreshToken(refreshTokenRequest.refreshToken());
        User user = token.getUser();

        refreshTokenService.revoke(token);

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String accessToken = jwtService.generateAccessToken(userDetails);
        String newRefreshToken = refreshTokenService.createRefreshToken(user);

        return buildAuthResponse(user, accessToken, newRefreshToken);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        RefreshToken token = refreshTokenService.validateRefreshToken(request.refreshToken());
        refreshTokenService.revoke(token);
    }

    public void sendEmailVerificationOtp(String email) {
        String normalizedEmail = EmailUtil.normalize(email);
        User user = userService.findByEmail(normalizedEmail);

        if (user.isVerified()) {
            throw new ResourceAlreadyVerifiedException("Email is already verified.");
        }

        otpService.sendOtp(new OtpSendRequest(
                normalizedEmail,
                normalizedEmail,
                OtpPurpose.EMAIL_VERIFICATION,
                OtpChannel.EMAIL
        ));
    }

    @Transactional
    public void verifyEmail(String email, String otp) {
        String normalizedEmail = EmailUtil.normalize(email);
        User user = userService.findByEmail(normalizedEmail);

        if (user.isVerified()) {
            throw new ResourceAlreadyVerifiedException("Email is already verified.");
        }

        otpService.verifyOtp(new OtpVerifyRequest(
                normalizedEmail,
                OtpPurpose.EMAIL_VERIFICATION,
                OtpChannel.EMAIL,
                otp
        ));

        userService.verifyUser(normalizedEmail);
    }

    public void sendPasswordResetOtp(String email) {
        String normalizedEmail = EmailUtil.normalize(email);
        User user = userService.findByEmail(normalizedEmail);

        if (user.isSuspended()) {
            throw new ForbiddenException("Account is suspended.");
        }

        otpService.sendOtp(new OtpSendRequest(
                normalizedEmail,
                normalizedEmail,
                OtpPurpose.PASSWORD_RESET,
                OtpChannel.EMAIL
        ));
    }

    @Transactional
    public void verifyPasswordReset(PasswordResetVerifyRequest request) {
        String normalizedEmail = EmailUtil.normalize(request.email());
        User user = userService.findByEmail(normalizedEmail);

        if (user.isSuspended()) {
            throw new ForbiddenException("Account is suspended.");
        }

        otpService.verifyOtp(new OtpVerifyRequest(
                normalizedEmail,
                OtpPurpose.PASSWORD_RESET,
                OtpChannel.EMAIL,
                request.otp()
        ));

        userService.updatePassword(user, request.newPassword());
        refreshTokenService.revokeAllByUserId(user.getId());
    }

    public void sendAccountDeletionOtp(UUID userId) {
        User user = userService.findEntityById(userId);
        otpService.sendOtp(new OtpSendRequest(
                user.getId().toString(),
                user.getEmail(),
                OtpPurpose.ACCOUNT_DELETION,
                OtpChannel.EMAIL
        ));
    }

    @Transactional
    public void verifyAccountDeletion(UUID userId, String otp) {
        User user = userService.findEntityById(userId);

        otpService.verifyOtp(new OtpVerifyRequest(
                user.getId().toString(),
                OtpPurpose.ACCOUNT_DELETION,
                OtpChannel.EMAIL,
                otp
        ));

        refreshTokenService.revokeAllByUserId(userId);
        profileService.softDeleteByUserId(userId);
        userService.softDeleteUser(user, userId);
    }

    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        UserDto userDto = userMapper.toDto(user);
        Instant expiresAt = Instant.now().plus(
                Duration.ofMinutes(appProperties.getJwt().getAccessTokenExpiresInMins())
        );
        return AuthResponse.of(userDto, "Bearer", accessToken, refreshToken, expiresAt);
    }
}
