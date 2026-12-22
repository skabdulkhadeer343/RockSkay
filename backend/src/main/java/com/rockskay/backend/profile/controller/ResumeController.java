package com.rockskay.backend.profile.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import com.rockskay.backend.profile.dto.ResumeDownloadLogResponse;
import com.rockskay.backend.profile.dto.ResumeDownloadTokenResponse;
import com.rockskay.backend.profile.dto.ResumeDownloadVerifyRequest;
import com.rockskay.backend.profile.service.ResumeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.RESUMES)
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping("/{resumeId}/download/send-otp")
    public ResponseEntity<EmptyResponse> sendDownloadOtp(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId
    ) {
        resumeService.sendDownloadOtp(userDetails.getUserId(), resumeId);
        return ResponseEntity.ok(EmptyResponse.of("Resume download OTP sent successfully."));
    }

    @PostMapping("/{resumeId}/download/verify-otp")
    public ResponseEntity<ApiResponse<ResumeDownloadTokenResponse>> verifyDownloadOtp(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId,
            @Valid @RequestBody ResumeDownloadVerifyRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                resumeService.verifyDownloadOtp(userDetails.getUserId(), resumeId, request.otp()),
                "OTP verified. Use the download token within 60 seconds."
        ));
    }

    @GetMapping("/{resumeId}/download")
    public ResponseEntity<Resource> downloadResume(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId,
            @RequestParam(required = false) String token
    ) {
        ResumeService.DownloadedResume downloaded =
                resumeService.downloadResume(userDetails.getUserId(), resumeId, token);

        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(downloaded.fileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(downloaded.resource());
    }

    @GetMapping("/{resumeId}/download-logs")
    public ResponseEntity<ApiResponse<List<ResumeDownloadLogResponse>>> getDownloadLogs(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID resumeId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                resumeService.getDownloadLogs(userDetails.getUserId(), resumeId),
                "Download logs fetched successfully."
        ));
    }
}
