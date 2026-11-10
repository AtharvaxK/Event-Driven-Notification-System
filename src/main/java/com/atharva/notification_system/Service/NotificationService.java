package com.atharva.notification_system.Service;

import com.atharva.notification_system.DTO.NotificationPayloadDto;
import com.atharva.notification_system.DTO.SendNotificationDetails;
import com.atharva.notification_system.DTO.SendNotificationRequest;
import com.atharva.notification_system.DTO.SendNotificationResponse;
import com.atharva.notification_system.Entity.Notification;
import com.atharva.notification_system.Entity.Outbox;
import com.atharva.notification_system.Enums.Status;
import com.atharva.notification_system.Exceptions.NotificationException;
import com.atharva.notification_system.Exceptions.NotificationNotFoundException;
import com.atharva.notification_system.Repository.NotificationRepository;
import com.atharva.notification_system.Repository.OutboxRepository;
import jakarta.transaction.Transactional;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@Service
@RequiredArgsConstructor

public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final DeduplicationService deduplicationService;

    @Transactional
    public SendNotificationResponse sendNotification(SendNotificationRequest notificationRequest){
        String idempotencyKey= notificationRequest.getExternalRequestId();

        if(idempotencyKey!=null &&notificationRepository.existsByExternalRequestId(idempotencyKey)){
            Notification notification=notificationRepository.findByExternalRequestId(idempotencyKey);
            SendNotificationResponse sendNotificationResponse=new SendNotificationResponse();
            sendNotificationResponse.setNotificationId(notification.getId());
            sendNotificationResponse.setStatus(notification.getStatus());
            sendNotificationResponse.setAcceptedAt(notification.getCreatedAt());
            sendNotificationResponse.setMessage("Notification Already Exist!");

            return sendNotificationResponse;
        }

        Notification notification=new Notification();
        notification.setUserid(notificationRequest.getUserId());
        notification.setEmail(notificationRequest.getEmail());
        notification.setTemplateType(notificationRequest.getTemplateType());
        notification.setSubject(notificationRequest.getSubject());
        notification.setVariables(notificationRequest.getVariables());
        notification.setExternalRequestId(notificationRequest.getExternalRequestId());
        notification.setStatus(Status.PENDING);

        notificationRepository.save(notification);

        NotificationPayloadDto notificationPayloadDto=new NotificationPayloadDto();
        notificationPayloadDto.setNotificationId(notification.getId());
        notificationPayloadDto.setUserId(notification.getUserid());
        notificationPayloadDto.setEmail(notification.getEmail());
        notificationPayloadDto.setSubject(notification.getSubject());
        notificationPayloadDto.setVariables(notification.getVariables());
        notificationPayloadDto.setTemplateType(notification.getTemplateType());

        String payload=objectMapper.writeValueAsString(notificationPayloadDto);
        Outbox outbox=new Outbox();
        outbox.setNotification(notification);
        outbox.setPayload(payload);

        outboxRepository.save(outbox);

        SendNotificationResponse sendNotificationResponse=new SendNotificationResponse();
        sendNotificationResponse.setNotificationId(notification.getId());
        sendNotificationResponse.setStatus(notification.getStatus());
        sendNotificationResponse.setMessage("Notification queued for processing");
        sendNotificationResponse.setAcceptedAt(notification.getCreatedAt());

        return sendNotificationResponse;
    }

    public SendNotificationDetails sendNotificationDetails(UUID notificationId) {

        Notification notification=notificationRepository.findById(notificationId).orElse(null);


        if(notification==null){
            return null;
        }

        SendNotificationDetails sendNotificationDetails=new SendNotificationDetails();
        sendNotificationDetails.setNotificationId(notificationId);
        sendNotificationDetails.setExternalRequestId(notification.getExternalRequestId());
        sendNotificationDetails.setStatus(notification.getStatus());
        sendNotificationDetails.setAttempts(notification.getAttempts());;
        sendNotificationDetails.setLastError(notification.getLastError());
        sendNotificationDetails.setCreatedAt(notification.getCreatedAt());
        sendNotificationDetails.setSentAt(notification.getSentAt());
        sendNotificationDetails.setFailedAt(notification.getFailedAt());

        return sendNotificationDetails;
    }

    @Transactional
    public SendNotificationResponse retryNotification(UUID notificationId){
        Notification notification=notificationRepository.findById(notificationId).orElseThrow(()->
                new NotificationNotFoundException("Notification not found"));

        if (notification.getStatus()!=Status.DLT) {
            throw new NotificationException("Only failed notifications can be retried ,current Status :"+notification.getStatus());
        }

        deduplicationService.clearProcessed(notificationId);
        notification.setStatus(Status.PENDING);
        notification.setFailedAt(null);
        notification.setLastError(null);

        notificationRepository.save(notification);

        NotificationPayloadDto notificationPayloadDto=new NotificationPayloadDto();
        notificationPayloadDto.setNotificationId(notification.getId());
        notificationPayloadDto.setUserId(notification.getUserid());
        notificationPayloadDto.setEmail(notification.getEmail());
        notificationPayloadDto.setSubject(notification.getSubject());
        notificationPayloadDto.setVariables(notification.getVariables());
        notificationPayloadDto.setTemplateType(notification.getTemplateType());
        String payload;
        try {
            payload = objectMapper.writeValueAsString(notificationPayloadDto);
        } catch (Exception e) {
            throw new NotificationException("Failed to serialize notification payload for JSON processing");
        }
        Outbox outbox=new Outbox();
        outbox.setNotification(notification);
        outbox.setPayload(payload);

        outboxRepository.save(outbox);

        SendNotificationResponse sendNotificationResponse=new SendNotificationResponse();
        sendNotificationResponse.setNotificationId(notification.getId());
        sendNotificationResponse.setStatus(notification.getStatus());
        sendNotificationResponse.setMessage("Notification queued for processing");
        sendNotificationResponse.setAcceptedAt(notification.getCreatedAt());

        return sendNotificationResponse;
    }
}
