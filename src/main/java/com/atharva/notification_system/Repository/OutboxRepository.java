package com.atharva.notification_system.Repository;

import com.atharva.notification_system.Entity.Outbox;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<Outbox, UUID> {
    List<Outbox> findTop100AllByPublishedFalse();
}