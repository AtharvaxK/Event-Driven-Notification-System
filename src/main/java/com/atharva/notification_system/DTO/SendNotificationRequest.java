package com.atharva.notification_system.DTO;

import com.atharva.notification_system.Enums.TemplateType;
import jakarta.validation.constraints.Email;
import lombok.Data;

import java.util.UUID;

@Data
public class SendNotificationRequest {
    private String userId;
    @Email
    private String email;
    private TemplateType templateType;
    private String subject;
    private String variables;
    private String externalRequestId;
}
