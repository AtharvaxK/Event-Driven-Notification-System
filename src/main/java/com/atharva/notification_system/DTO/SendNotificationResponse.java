package com.atharva.notification_system.DTO;

import com.atharva.notification_system.Enums.Status;
import com.atharva.notification_system.Enums.TemplateType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class SendNotificationResponse {

   private UUID notificationId;
   private Status status;
   private String message;
   private LocalDateTime acceptedAt;
}
