package com.gozon.orders.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gozon.orders.domain.Order;
import com.gozon.orders.domain.OrderStatus;
import com.gozon.orders.domain.OutboxNotification;
import com.gozon.orders.exception.ResourceNotFoundException;
import com.gozon.orders.repository.OrderRepository;
import com.gozon.orders.repository.OutboxNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxNotificationRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private static final int MONEY_SCALE = 2;

    @Transactional
    public Order createOrder(Long userId, BigDecimal amount) {
        // Нормализуем сумму к 2 знакам
        BigDecimal normalizedAmount = amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        
        // 1. Save Order
        Order order = new Order();
        order.setUserId(userId);
        order.setAmount(normalizedAmount);
        order.setStatus(OrderStatus.NEW);
        order = orderRepository.save(order);
        log.info("Created order: {}", order.getId());

        // 2. Save Outbox Event
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "orderId", order.getId(),
                    "userId", order.getUserId(),
                    "amount", order.getAmount()
            ));

            OutboxNotification notification = OutboxNotification.builder()
                    .eventType("ORDER_CREATED")
                    .payload(payload)
                    .status(OutboxNotification.NotificationStatus.PENDING)
                    .build();
            
            outboxRepository.save(notification);
            log.info("Saved Outbox event for order: {}", order.getId());

        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize order event", e);
        }

        return order;
    }
    
    @Transactional(readOnly = true)
    public Order getOrder(UUID id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заказ не найден: " + id));
    }
    
    @Transactional(readOnly = true)
    public List<Order> getAllOrders(Long userId) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }
}
