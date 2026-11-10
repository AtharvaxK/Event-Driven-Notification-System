package com.atharva.notification_system.Repository;

import com.atharva.notification_system.Entity.DeliveryLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeliveryLogRepository extends JpaRepository<DeliveryLog, UUID> {

    List<DeliveryLog> findAllByNotificationId(UUID notificationId);
}
