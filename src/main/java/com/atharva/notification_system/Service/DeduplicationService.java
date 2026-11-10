package com.atharva.notification_system.Service;

import com.atharva.notification_system.Config.RedisConfig;
import com.atharva.notification_system.Entity.Notification;
import com.atharva.notification_system.Entity.ProcessedEvent;
import com.atharva.notification_system.Repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class DeduplicationService {

    private final RedisTemplate<String,String> redisTemplate;
    private final ProcessedEventRepository processedEventRepository;

    public boolean isProcessed(UUID notificationId){

        String key="processed:"+notificationId;

        if (redisTemplate.hasKey(key)){
            return true;
        }
        return processedEventRepository.existsByEventKey(String.valueOf(notificationId));
    }

    public void markProcessed(UUID notificationId, Notification notification){

        redisTemplate.opsForValue().set("processed:"+notificationId,"true",24, TimeUnit.HOURS);
        ProcessedEvent processedEvent=new ProcessedEvent();
        processedEvent.setEventKey(String.valueOf(notificationId));
        processedEvent.setNotification(notification);

        processedEventRepository.save(processedEvent);
    }

    public void clearProcessed(UUID notificationId){
        redisTemplate.delete("processed:"+notificationId);
        processedEventRepository.deleteByEventKey(String.valueOf(notificationId));
    }
}
