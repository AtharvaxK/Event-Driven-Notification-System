package com.atharva.notification_system.Consumer;

import com.atharva.notification_system.DTO.NotificationPayloadDto;
import com.atharva.notification_system.Entity.DeliveryLog;
import com.atharva.notification_system.Entity.Notification;
import com.atharva.notification_system.Enums.Status;
import com.atharva.notification_system.Repository.DeliveryLogRepository;
import com.atharva.notification_system.Repository.NotificationRepository;
import com.atharva.notification_system.Service.DeduplicationService;
import com.atharva.notification_system.Service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.BackOff;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailConsumer {
    private final ObjectMapper objectMapper;
    private final EmailService emailService;
    private final DeduplicationService deduplicationService;
    private final NotificationRepository notificationRepository;
    private final DeliveryLogRepository deliveryLogRepository;


    @RetryableTopic(attempts = "3",backOff = @BackOff(delay = 5000,multiplier = 2),autoCreateTopics = "true")
    @KafkaListener(topics = "email-notifications" ,groupId = "email-notification-group")
    public void listen(String message){
        NotificationPayloadDto notificationPayload=null;
        try {
            notificationPayload=objectMapper.readValue(message, NotificationPayloadDto.class);

        } catch (JacksonException e) {
            throw new RuntimeException("Failed to convert Kafka msg to Notification Object");
        }
        Notification notification = notificationRepository.findById(notificationPayload.getNotificationId()).orElseThrow();
        boolean exists= deduplicationService.isProcessed(notificationPayload.getNotificationId());
        try {
            if(!exists) {
                emailService.sendEmail(notification.getEmail(), notification.getSubject(),
                        "Notification type: " + notification.getTemplateType() + "\n" + notification.getVariables()

                );
                deduplicationService.markProcessed(notificationPayload.getNotificationId(),notification);
                notificationRepository.updateStatusAndSentAt(notificationPayload.getNotificationId(), Status.SENT, LocalDateTime.now());

                int currentAttempt = notificationRepository.findById(notificationPayload.getNotificationId())
                        .map(Notification::getAttempts)
                        .orElse(0);

                DeliveryLog deliveryLog=new DeliveryLog();
                deliveryLog.setNotification(notification);
                deliveryLog.setStatus(Status.SENT);
                deliveryLog.setAttemptedAt(LocalDateTime.now());
                deliveryLog.setStatusCode(250);
                deliveryLog.setProviderResponse("Email accepted by MailHog");
                deliveryLog.setAttemptNumber(currentAttempt);

                deliveryLogRepository.save(deliveryLog);

                log.info("Redis set for notification");
            }
            else {
                log.info("Duplicate, skipping");
                return;
            }

        } catch (Exception e) {
            log.error("Email send error retrying...");
            int currentAttempt = notificationRepository.findById(notificationPayload.getNotificationId())
                    .map(Notification::getAttempts)
                    .orElse(0);

            DeliveryLog deliveryLog=new DeliveryLog();
            deliveryLog.setErrorMessage(e.getMessage());
            deliveryLog.setNotification(notification);
            deliveryLog.setStatus(Status.FAILED);
            deliveryLog.setStatusCode(550);
            deliveryLog.setAttemptNumber(currentAttempt);
            deliveryLog.setAttemptedAt(LocalDateTime.now());


            deliveryLogRepository.save(deliveryLog);
            notificationRepository.incrementAttempts(notificationPayload.getNotificationId());
            throw new RuntimeException("Failed to send email");
        }
        log.info("Email sent successfully");

    }

    @DltHandler
    public void dltHandler(String message){
        Notification notification=null;
        try{
            notification=objectMapper.readValue(message, Notification.class);
        } catch (JacksonException e) {
            log.error("Failed to convert Kafka msg to Notification Object");
            throw new RuntimeException(e);
        }
        log.error("Permanent failure for notificationId: {}, email: {}",
                notification.getId(), notification.getEmail());

        int currentAttempt = notificationRepository.findById(notification.getId())
                .map(Notification::getAttempts)
                .orElse(0);


        DeliveryLog deliveryLog=new DeliveryLog();
        deliveryLog.setErrorMessage("Failed to send notification.In DLT");
        deliveryLog.setNotification(notification);
        deliveryLog.setStatus(Status.DLT);
        deliveryLog.setStatusCode(550);
        deliveryLog.setAttemptNumber(currentAttempt);
        deliveryLog.setAttemptedAt(LocalDateTime.now());

        deliveryLogRepository.save(deliveryLog);
        notificationRepository.updateStatusAndFailedAt(notification.getId(),Status.DLT,LocalDateTime.now(),"Failed to send notification.In DLT");
    }
}
