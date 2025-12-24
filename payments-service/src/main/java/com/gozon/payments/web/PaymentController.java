package com.gozon.payments.web;

import com.gozon.payments.dto.BalanceResponse;
import com.gozon.payments.exception.ValidationException;
import com.gozon.payments.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Платежи", description = "Управление балансом пользователей")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/topup")
    @Operation(summary = "Пополнить баланс", description = "Пополнение счета пользователя на указанную сумму")
    public ResponseEntity<BalanceResponse> topup(
            @Parameter(description = "ID пользователя", example = "1", required = true)
            @RequestParam Long userId,
            @Parameter(description = "Сумма пополнения (положительное число)", example = "1000", required = true)
            @RequestParam BigDecimal amount) {
        
        // Валидация
        if (userId == null || userId <= 0) {
            throw new ValidationException("ID пользователя должен быть положительным числом");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Сумма пополнения должна быть больше нуля");
        }
        if (amount.compareTo(new BigDecimal("1000000")) > 0) {
            throw new ValidationException("Максимальная сумма пополнения - 1000000");
        }
        
        var account = paymentService.deposit(userId, amount);
        return ResponseEntity.ok(new BalanceResponse(account.getUserId(), account.getBalance()));
    }

    @GetMapping("/balance")
    @Operation(summary = "Получить баланс", description = "Запрос текущего баланса пользователя")
    public ResponseEntity<BalanceResponse> getBalance(
            @Parameter(description = "ID пользователя", example = "1", required = true)
            @RequestParam Long userId) {
        
        if (userId == null || userId <= 0) {
            throw new ValidationException("ID пользователя должен быть положительным числом");
        }
        
        var balance = paymentService.getBalance(userId);
        return ResponseEntity.ok(new BalanceResponse(userId, balance));
    }
}
