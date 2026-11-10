package com.atharva.notification_system.Service;

import com.atharva.notification_system.Entity.Outbox;
import com.atharva.notification_system.Enums.Status;
import com.atharva.notification_system.Repository.NotificationRepository;
import com.atharva.notification_system.Repository.OutboxRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OutBoxPublisherService {

    private final OutboxRepository outboxRepository;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final NotificationRepository notificationRepository;

    @Transactional
    @Scheduled(fixedDelay = 5000)
    @SchedulerLock(name = "uniqueLock",lockAtMostFor = "5m",lockAtLeastFor = "3s")
    public void publishNotifications(){

        List<Outbox> outboxList=outboxRepository.findTop100AllByPublishedFalse();

        for(Outbox outbox:outboxList){
            try {
                kafkaTemplate.send("email-notifications",
                        outbox.getNotification().getUserid(),
                        outbox.getPayload()).get();

                notificationRepository.updateStatus(outbox.getNotification().getId(), Status.QUEUED);
                outbox.setPublished(true);
                outbox.setPublishedAt(LocalDateTime.now());
                outboxRepository.save(outbox);
                log.info("Notification sent to kafka: {}", outbox.getNotification().getId());

            }
            catch (Exception e){
                log.error("Failed to publish to Kafka, will retry next cycle: {}", e.getMessage());
            }

        }

    }
}
