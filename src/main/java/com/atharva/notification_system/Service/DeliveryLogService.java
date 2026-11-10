package com.atharva.notification_system.Service;

import com.atharva.notification_system.DTO.DeliveryLogsResponse;
import com.atharva.notification_system.Entity.DeliveryLog;
import com.atharva.notification_system.Repository.DeliveryLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeliveryLogService {

    private final DeliveryLogRepository deliveryLogRepository;


    public List<DeliveryLogsResponse> sendDeliveryLogs(UUID notificationId) {

        List<DeliveryLog> deliveryLog=deliveryLogRepository.findAllByNotificationId(notificationId);
        List<DeliveryLogsResponse>deliveryLogsResponseList=new ArrayList<>();

        for (DeliveryLog deliveryLog1:deliveryLog){
            DeliveryLogsResponse deliveryLogsResponse=new DeliveryLogsResponse();
            deliveryLogsResponse.setAttemptNo(deliveryLog1.getAttemptNumber());
            deliveryLogsResponse.setStatus(deliveryLog1.getStatus());
            deliveryLogsResponse.setStatusCode(deliveryLog1.getStatusCode());
            deliveryLogsResponse.setErrorMessage(deliveryLog1.getErrorMessage());
            deliveryLogsResponse.setProviderResponse(deliveryLog1.getProviderResponse());
            deliveryLogsResponse.setAttemptedAt(deliveryLog1.getAttemptedAt());

            deliveryLogsResponseList.add(deliveryLogsResponse);
        }
        return deliveryLogsResponseList;
    }
}
