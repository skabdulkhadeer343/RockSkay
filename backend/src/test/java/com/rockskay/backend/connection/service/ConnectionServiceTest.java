package com.rockskay.backend.connection.service;

import com.rockskay.backend.auth.exception.ForbiddenException;
import com.rockskay.backend.common.exception.resource.DuplicateResourceException;
import com.rockskay.backend.connection.constants.ConnectionStatus;
import com.rockskay.backend.connection.dto.ConnectionResponse;
import com.rockskay.backend.connection.entity.Connection;
import com.rockskay.backend.connection.repository.ConnectionRepository;
import com.rockskay.backend.user.entity.User;
import com.rockskay.backend.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConnectionServiceTest {

    @Mock private ConnectionRepository connectionRepository;
    @Mock private UserService userService;

    @InjectMocks
    private ConnectionService connectionService;

    private UUID aliceId;
    private UUID bobId;
    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        aliceId = UUID.randomUUID();
        bobId = UUID.randomUUID();
        alice = User.builder().id(aliceId).firstName("Alice").lastName("A").email("a@example.com").passwordHash("h").build();
        bob = User.builder().id(bobId).firstName("Bob").lastName("B").email("b@example.com").passwordHash("h").build();
    }

    @Test
    void sendRequest_rejectsSelfAndDuplicates() {
        assertThrows(ForbiddenException.class, () -> connectionService.sendRequest(aliceId, aliceId));

        Connection existing = Connection.builder()
                .id(UUID.randomUUID())
                .requester(alice)
                .recipient(bob)
                .status(ConnectionStatus.PENDING)
                .build();
        when(userService.findEntityById(aliceId)).thenReturn(alice);
        when(userService.findEntityById(bobId)).thenReturn(bob);
        when(connectionRepository.findActiveBetween(aliceId, bobId)).thenReturn(Optional.of(existing));

        assertThrows(DuplicateResourceException.class, () -> connectionService.sendRequest(aliceId, bobId));
    }

    @Test
    void acceptRequest_allowsOnlyRecipient() {
        UUID connectionId = UUID.randomUUID();
        Connection connection = Connection.builder()
                .id(connectionId)
                .requester(alice)
                .recipient(bob)
                .status(ConnectionStatus.PENDING)
                .build();

        when(connectionRepository.findByIdAndDeletedAtIsNull(connectionId)).thenReturn(Optional.of(connection));
        when(connectionRepository.save(any(Connection.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThrows(ForbiddenException.class, () -> connectionService.acceptRequest(aliceId, connectionId));

        ConnectionResponse accepted = connectionService.acceptRequest(bobId, connectionId);
        assertEquals(ConnectionStatus.ACCEPTED, accepted.status());
    }
}
