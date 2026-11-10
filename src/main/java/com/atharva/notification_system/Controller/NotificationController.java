package com.atharva.notification_system.Controller;

import com.atharva.notification_system.DTO.DeliveryLogsResponse;
import com.atharva.notification_system.DTO.SendNotificationDetails;
import com.atharva.notification_system.DTO.SendNotificationRequest;
import com.atharva.notification_system.DTO.SendNotificationResponse;
import com.atharva.notification_system.Exceptions.NotificationException;
import com.atharva.notification_system.Exceptions.NotificationNotFoundException;
import com.atharva.notification_system.Service.DeliveryLogService;
import com.atharva.notification_system.Service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;


@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final DeliveryLogService deliveryLogService;


    @PostMapping
    public ResponseEntity<SendNotificationResponse> sendNotification(@Valid @RequestBody SendNotificationRequest sendNotificationRequest){
        SendNotificationResponse sendNotificationResponse=notificationService.sendNotification(sendNotificationRequest);

        return new ResponseEntity<>(sendNotificationResponse, HttpStatus.ACCEPTED);
    }

    @GetMapping("/{notificationId}")
    public ResponseEntity<SendNotificationDetails> sendNotificationDetails(@PathVariable UUID notificationId){
        SendNotificationDetails sendNotificationDetails=notificationService.sendNotificationDetails(notificationId);

        if (sendNotificationDetails==null){
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(sendNotificationDetails,HttpStatus.OK);
    }

    @GetMapping("/{notificationId}/delivery-logs")
    public ResponseEntity<List<DeliveryLogsResponse>> sendDeliveryLog(@PathVariable("notificationId") UUID notificationId){

        List<DeliveryLogsResponse> deliveryLogsResponse=deliveryLogService.sendDeliveryLogs(notificationId);

        if(deliveryLogsResponse.isEmpty()){
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<>(deliveryLogsResponse,HttpStatus.OK);
    }

    @PostMapping("/{notificationId}/retry")
    public ResponseEntity<SendNotificationResponse> retryNotification(@PathVariable UUID notificationId){
        SendNotificationResponse sendNotificationResponse;
        try {
            sendNotificationResponse=notificationService.retryNotification(notificationId);
        }
        catch (NotificationNotFoundException e){
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
        catch (NotificationException e){
             return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<>(sendNotificationResponse,HttpStatus.ACCEPTED);
    }

}
