package com.atharva.notification_system.DTO;

import com.atharva.notification_system.Enums.Status;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DeliveryLogsResponse {

    private int attemptNo;
    private Status status;
    private int statusCode;
    private String errorMessage;
    private String providerResponse;
    private LocalDateTime attemptedAt;
}
