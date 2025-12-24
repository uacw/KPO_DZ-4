package com.gozon.orders.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gozon.orders.domain.Order;
import com.gozon.orders.domain.OrderStatus;
import com.gozon.orders.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderResultConsumer {

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "orders.result.topic", groupId = "orders-group")
    @Transactional
    public void handlePaymentResult(String message) {
        log.info("Received payment result: {}", message);

        try {
            JsonNode payload = objectMapper.readTree(message);
            UUID orderId = UUID.fromString(payload.get("orderId").asText());
            String statusStr = payload.get("status").asText();

            Order order = orderRepository.findById(orderId).orElseThrow();
            order.setStatus(OrderStatus.valueOf(statusStr));
            orderRepository.save(order);
            
            log.info("Updated status for order {} to {}", orderId, statusStr);

        } catch (Exception e) {
            log.error("Error processing payment result", e);
        }
    }
}
