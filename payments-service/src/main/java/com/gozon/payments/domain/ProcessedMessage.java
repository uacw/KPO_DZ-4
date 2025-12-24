package com.gozon.payments.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Entity
@Table(name = "processed_messages")
@NoArgsConstructor
@AllArgsConstructor
public class ProcessedMessage {
    @Id
    private UUID messageId;
    private LocalDateTime processedAt;
}
