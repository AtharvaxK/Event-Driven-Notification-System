package com.atharva.notification_system.DTO;

import com.atharva.notification_system.Enums.Status;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class SendNotificationDetails {

    private UUID notificationId;
    private String externalRequestId;
    private Status status;
    private int attempts;
    private String lastError;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
    private LocalDateTime failedAt;
}
