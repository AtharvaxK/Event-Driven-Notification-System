package com.atharva.notification_system.Repository;

import com.atharva.notification_system.Entity.Notification;
import com.atharva.notification_system.Enums.Status;
import io.lettuce.core.dynamic.annotation.Param;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    boolean existsByExternalRequestId(String externalRequestId);

    Notification findByExternalRequestId(String externalRequestId);

    @Transactional
    @Modifying
    @Query("UPDATE Notification n SET n.status = :status, n.sentAt = :sentAt, n.attempts = n.attempts + 1 WHERE n.id = :id")
    void updateStatusAndSentAt(@Param("id") UUID id, @Param("status") Status status, @Param("sentAt") LocalDateTime sentAt);

    @Transactional
    @Modifying
    @Query("UPDATE Notification n SET n.status = :status, n.failedAt = :failedAt, n.lastError = :lastError, n.attempts = n.attempts + 1 WHERE n.id = :id")
    void updateStatusAndFailedAt(@Param("id") UUID id, @Param("status") Status status, @Param("failedAt") LocalDateTime failedAt, @Param("lastError") String lastError);

    @Modifying
    @Transactional
    @Query("UPDATE Notification n SET n.status = :status WHERE n.id = :id")
    void updateStatus(@Param("id") UUID id, @Param("status") Status status);

    @Transactional
    @Modifying
    @Query("UPDATE Notification n SET n.attempts = n.attempts + 1 WHERE n.id = :id")
    void incrementAttempts(@Param("id") UUID id);
}