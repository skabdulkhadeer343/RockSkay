package com.rockskay.backend.auth.controller;

import com.rockskay.backend.auth.dto.AccountDeleteVerifyRequest;
import com.rockskay.backend.auth.service.AuthService;
import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.ACCOUNT)
public class AccountController {

    private final AuthService authService;

    @PostMapping("/delete/send")
    public ResponseEntity<EmptyResponse> sendAccountDeletionOtp(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        authService.sendAccountDeletionOtp(userDetails.getUserId());
        return ResponseEntity.ok(EmptyResponse.of("Account deletion OTP sent successfully."));
    }

    @PostMapping("/delete/verify")
    public ResponseEntity<EmptyResponse> verifyAccountDeletion(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody AccountDeleteVerifyRequest request
    ) {
        authService.verifyAccountDeletion(userDetails.getUserId(), request.otp());
        return ResponseEntity.ok(EmptyResponse.of("Account deleted successfully."));
    }
}
