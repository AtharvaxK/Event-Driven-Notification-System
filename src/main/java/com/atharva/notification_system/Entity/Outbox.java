package com.atharva.notification_system.Entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Outbox {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "notification_id")
    private Notification notification;

    @ColumnDefault("'NOTIFICATION_CREATED'")
    private String eventType;

    @Column(columnDefinition = "TEXT")
    private String payload;

    @ColumnDefault("FALSE")
    private boolean published;

    private LocalDateTime publishedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;
}
