package com.rockskay.backend.connection.repository;

import com.rockskay.backend.connection.constants.ConnectionStatus;
import com.rockskay.backend.connection.entity.Connection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConnectionRepository extends JpaRepository<Connection, UUID> {

    Optional<Connection> findByIdAndDeletedAtIsNull(UUID id);

    @Query("""
            SELECT c FROM Connection c
            WHERE c.deletedAt IS NULL
              AND ((c.requester.id = :userA AND c.recipient.id = :userB)
                OR (c.requester.id = :userB AND c.recipient.id = :userA))
            """)
    Optional<Connection> findActiveBetween(@Param("userA") UUID userA, @Param("userB") UUID userB);

    @Query("""
            SELECT COUNT(c) > 0 FROM Connection c
            WHERE c.deletedAt IS NULL
              AND c.status = com.rockskay.backend.connection.constants.ConnectionStatus.ACCEPTED
              AND ((c.requester.id = :userA AND c.recipient.id = :userB)
                OR (c.requester.id = :userB AND c.recipient.id = :userA))
            """)
    boolean areConnected(@Param("userA") UUID userA, @Param("userB") UUID userB);

    @Query("""
            SELECT c FROM Connection c
            JOIN FETCH c.requester
            JOIN FETCH c.recipient
            WHERE c.deletedAt IS NULL
              AND c.status = com.rockskay.backend.connection.constants.ConnectionStatus.ACCEPTED
              AND (c.requester.id = :userId OR c.recipient.id = :userId)
            """)
    List<Connection> findAcceptedConnectionsForUser(@Param("userId") UUID userId);

    List<Connection> findByRecipient_IdAndStatusAndDeletedAtIsNull(UUID recipientId, ConnectionStatus status);

    List<Connection> findByRequester_IdAndStatusAndDeletedAtIsNull(UUID requesterId, ConnectionStatus status);
}
