package com.atharva.notification_system.DTO;

import com.atharva.notification_system.Enums.TemplateType;
import lombok.Data;

import java.util.UUID;

@Data
public class NotificationPayloadDto {

    private UUID notificationId;
    private String userId;
    private String email;
    private String subject;
    private String variables;
    private TemplateType templateType;

}
