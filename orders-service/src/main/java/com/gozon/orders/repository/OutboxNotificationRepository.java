package com.gozon.orders.repository;

import com.gozon.orders.domain.OutboxNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutboxNotificationRepository extends JpaRepository<OutboxNotification, Long> {
    List<OutboxNotification> findByStatus(OutboxNotification.NotificationStatus status);
}
