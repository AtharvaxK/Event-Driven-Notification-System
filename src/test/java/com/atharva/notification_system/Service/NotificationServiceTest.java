package com.atharva.notification_system.Service;

import com.atharva.notification_system.DTO.SendNotificationDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.UUID;

public class NotificationServiceTest {
    private  NotificationService notificationService;


    @Test
    void shouldSendNotificationDetails(){

        UUID id = UUID.fromString("17ab286e-4da1-4aea-8960-a462e64fecce");
        SendNotificationDetails sendNotificationDetails = notificationService.sendNotificationDetails(id);
        assertEquals(id,sendNotificationDetails.getNotificationId());
    }
}
