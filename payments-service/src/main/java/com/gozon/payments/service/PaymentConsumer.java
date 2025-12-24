package com.gozon.payments.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gozon.payments.domain.Account;
import com.gozon.payments.domain.ProcessedMessage;
import com.gozon.payments.repository.AccountRepository;
import com.gozon.payments.repository.ProcessedMessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentConsumer {

    private final ProcessedMessageRepository processedMessageRepository;
    private final AccountRepository accountRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "orders.topic", groupId = "payments-group")
    @Transactional
    public void handleOrderCreated(String message) {
        log.info("Received order event: {}", message);

        try {
            JsonNode payload = objectMapper.readTree(message);
            UUID orderId = UUID.fromString(payload.get("orderId").asText());
            Long userId = payload.get("userId").asLong();
            BigDecimal amount = new BigDecimal(payload.get("amount").asText());
            
            // 1. Idempotency Check (Inbox)
            UUID messageId = orderId; // Using OrderID as MessageID for simplicity here
            if (processedMessageRepository.existsById(messageId)) {
                log.info("Message already processed: {}", messageId);
                return;
            }

            // 2. Process Payment
            Account account = accountRepository.findById(userId).orElse(null);
            boolean success = false;
            if (account != null && account.getBalance().compareTo(amount) >= 0) {
                account.setBalance(account.getBalance().subtract(amount));
                accountRepository.save(account);
                success = true;
                log.info("Payment SUCCESS for order: {}", orderId);
            } else {
                log.warn("Payment FAILED for order: {}. Insufficient funds or account not found.", orderId);
            }

            // 3. Save to Inbox
            processedMessageRepository.save(new ProcessedMessage(messageId, LocalDateTime.now()));

            // 4. Send Result back to Orders (Feedback Loop)
            String resultPayload = objectMapper.writeValueAsString(Map.of(
                    "orderId", orderId.toString(),
                    "status", success ? "FINISHED" : "CANCELLED"
            ));
            kafkaTemplate.send("orders.result.topic", resultPayload);

        } catch (Exception e) {
            log.error("Error processing message", e);
            throw new RuntimeException(e); // Trigger retry
        }
    }
}
