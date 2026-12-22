package com.rockskay.backend.connection.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.common.exception.resource.ResourceNotFoundException;
import com.rockskay.backend.connection.constants.ConnectionStatus;
import com.rockskay.backend.connection.dto.ConnectionResponse;
import com.rockskay.backend.connection.entity.Connection;
import com.rockskay.backend.connection.repository.ConnectionRepository;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConnectionService {

    private final ConnectionRepository connectionRepository;
    private final UserService userService;

    @Transactional
    public ConnectionResponse sendRequest(UUID requesterId, UUID recipientId) {
        if (requesterId.equals(recipientId)) {
            throw new ForbiddenException("You cannot connect with yourself.");
        }

        User requester = userService.findEntityById(requesterId);
        User recipient = userService.findEntityById(recipientId);

        Optional<Connection> existingOpt = connectionRepository.findActiveBetween(requesterId, recipientId);
        if (existingOpt.isPresent()) {
            Connection existing = existingOpt.get();
            if (existing.getStatus() == ConnectionStatus.ACCEPTED) {
                throw new DuplicateResourceException("You are already connected with this user.");
            }
            if (existing.getStatus() == ConnectionStatus.PENDING) {
                throw new DuplicateResourceException("A connection request already exists between you and this user.");
            }
        }

        Connection connection = Connection.builder()
                .requester(requester)
                .recipient(recipient)
                .status(ConnectionStatus.PENDING)
                .build();

        return toResponse(connectionRepository.save(connection));
    }

    @Transactional(readOnly = true)
    public List<ConnectionResponse> getConnections(UUID userId) {
        return connectionRepository.findAcceptedConnectionsForUser(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConnectionResponse> getIncomingRequests(UUID userId) {
        return connectionRepository.findByRecipient_IdAndStatusAndDeletedAtIsNull(userId, ConnectionStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConnectionResponse> getOutgoingRequests(UUID userId) {
        return connectionRepository.findByRequester_IdAndStatusAndDeletedAtIsNull(userId, ConnectionStatus.PENDING)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ConnectionResponse acceptRequest(UUID recipientUserId, UUID connectionId) {
        Connection connection = findActiveConnection(connectionId);
        if (!connection.getRecipient().getId().equals(recipientUserId)) {
            throw new ForbiddenException("Only the recipient can accept this connection request.");
        }
        if (connection.getStatus() != ConnectionStatus.PENDING) {
            throw new ForbiddenException("Only pending connection requests can be accepted.");
        }

        connection.setStatus(ConnectionStatus.ACCEPTED);
        return toResponse(connectionRepository.save(connection));
    }

    @Transactional
    public void rejectRequest(UUID recipientUserId, UUID connectionId) {
        Connection connection = findActiveConnection(connectionId);
        if (!connection.getRecipient().getId().equals(recipientUserId)) {
            throw new ForbiddenException("Only the recipient can reject this connection request.");
        }
        if (connection.getStatus() != ConnectionStatus.PENDING) {
            throw new ForbiddenException("Only pending connection requests can be rejected.");
        }

        connection.setStatus(ConnectionStatus.REJECTED);
        connection.softDelete(recipientUserId);
        connectionRepository.save(connection);
    }

    @Transactional
    public void removeConnection(UUID actorUserId, UUID connectionId) {
        Connection connection = findActiveConnection(connectionId);
        boolean isParticipant = connection.getRequester().getId().equals(actorUserId)
                || connection.getRecipient().getId().equals(actorUserId);
        if (!isParticipant) {
            throw new ForbiddenException("You are not part of this connection.");
        }

        connection.softDelete(actorUserId);
        connectionRepository.save(connection);
    }

    private Connection findActiveConnection(UUID connectionId) {
        return connectionRepository.findByIdAndDeletedAtIsNull(connectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Connection not found."));
    }

    private ConnectionResponse toResponse(Connection c) {
        return new ConnectionResponse(
                c.getId(),
                c.getRequester().getId(),
                c.getRequester().getFirstName(),
                c.getRequester().getLastName(),
                c.getRecipient().getId(),
                c.getRecipient().getFirstName(),
                c.getRecipient().getLastName(),
                c.getStatus(),
                c.getCreatedAt()
        );
    }
}
