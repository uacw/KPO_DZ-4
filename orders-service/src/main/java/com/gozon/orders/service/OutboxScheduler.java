package com.gozon.orders.service;

import com.gozon.orders.domain.OutboxNotification;
import com.gozon.orders.repository.OutboxNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxScheduler {

    private final OutboxNotificationRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Scheduled(fixedDelay = 2000) // Poll every 2 seconds
    @Transactional
    public void processOutbox() {
        List<OutboxNotification> pendingNotifications = outboxRepository.findByStatus(OutboxNotification.NotificationStatus.PENDING);
        
        if (!pendingNotifications.isEmpty()) {
            log.info("Found {} pending notifications to process", pendingNotifications.size());
        }

        for (OutboxNotification notification : pendingNotifications) {
            try {
                // Send to Kafka
                kafkaTemplate.send("orders.topic", notification.getPayload());
                
                // Update status to SENT
                notification.setStatus(OutboxNotification.NotificationStatus.SENT);
                outboxRepository.save(notification);
                log.info("Processed notification ID: {}", notification.getId());
            } catch (Exception e) {
                log.error("Failed to process notification ID: {}", notification.getId(), e);
            }
        }
    }
}
