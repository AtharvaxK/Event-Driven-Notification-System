package com.atharva.notification_system.Entity;

import com.atharva.notification_system.Enums.Status;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "notification_id")
    private Notification notification;

    private int attemptNumber;

    @Enumerated(EnumType.STRING)
    private Status status;

    private String providerResponse;

    private int statusCode;

    private String errorMessage;

    @CreationTimestamp
    private LocalDateTime attemptedAt;
}
