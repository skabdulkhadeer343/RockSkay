package com.rockskay.backend.connection.controller;

import com.rockskay.backend.common.constants.ApiEndpoints;
import com.rockskay.backend.common.dto.ApiResponse;
import com.rockskay.backend.common.dto.EmptyResponse;
import com.rockskay.backend.connection.dto.ConnectionResponse;
import com.rockskay.backend.connection.dto.SendConnectionRequest;
import com.rockskay.backend.connection.service.ConnectionService;
import com.rockskay.backend.infrastructure.security.user.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoints.CONNECTIONS)
public class ConnectionController {

    private final ConnectionService connectionService;

    @PostMapping("/requests")
    public ResponseEntity<ApiResponse<ConnectionResponse>> sendRequest(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody SendConnectionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(
                connectionService.sendRequest(userDetails.getUserId(), request.recipientUserId()),
                "Connection request sent successfully."
        ));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ConnectionResponse>>> getConnections(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                connectionService.getConnections(userDetails.getUserId()),
                "Connections fetched successfully."
        ));
    }

    @GetMapping("/requests/incoming")
    public ResponseEntity<ApiResponse<List<ConnectionResponse>>> getIncomingRequests(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                connectionService.getIncomingRequests(userDetails.getUserId()),
                "Incoming connection requests fetched successfully."
        ));
    }

    @GetMapping("/requests/outgoing")
    public ResponseEntity<ApiResponse<List<ConnectionResponse>>> getOutgoingRequests(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                connectionService.getOutgoingRequests(userDetails.getUserId()),
                "Outgoing connection requests fetched successfully."
        ));
    }

    @PatchMapping("/{connectionId}/accept")
    public ResponseEntity<ApiResponse<ConnectionResponse>> acceptRequest(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID connectionId
    ) {
        return ResponseEntity.ok(ApiResponse.of(
                connectionService.acceptRequest(userDetails.getUserId(), connectionId),
                "Connection request accepted."
        ));
    }

    @PatchMapping("/{connectionId}/reject")
    public ResponseEntity<EmptyResponse> rejectRequest(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID connectionId
    ) {
        connectionService.rejectRequest(userDetails.getUserId(), connectionId);
        return ResponseEntity.ok(EmptyResponse.of("Connection request rejected."));
    }

    @DeleteMapping("/{connectionId}")
    public ResponseEntity<EmptyResponse> removeConnection(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable UUID connectionId
    ) {
        connectionService.removeConnection(userDetails.getUserId(), connectionId);
        return ResponseEntity.ok(EmptyResponse.of("Connection removed successfully."));
    }
}
