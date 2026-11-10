package com.atharva.notification_system.Repository;

import com.atharva.notification_system.Entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {
    boolean existsByEventKey(String notificationId);

    void deleteByEventKey(String s);
}
