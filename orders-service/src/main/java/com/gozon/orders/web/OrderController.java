package com.gozon.orders.web;

import com.gozon.orders.domain.Order;
import com.gozon.orders.exception.ValidationException;
import com.gozon.orders.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Tag(name = "Заказы", description = "Управление заказами пользователей")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    @Operation(summary = "Создать заказ", description = "Создание нового заказа с асинхронной обработкой оплаты")
    public ResponseEntity<Order> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        // Дополнительная валидация
        if (request.getAmount().compareTo(new BigDecimal("1000000")) > 0) {
            throw new ValidationException("Максимальная сумма заказа - 1000000");
        }
        
        return ResponseEntity.ok(orderService.createOrder(request.getUserId(), request.getAmount()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Получить заказ", description = "Получение информации о заказе по его ID")
    public ResponseEntity<Order> getOrder(
            @Parameter(description = "ID заказа", required = true)
            @PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrder(id));
    }
    
    @GetMapping
    @Operation(summary = "Список заказов", description = "Получение всех заказов пользователя (отсортировано по дате, новые первыми)")
    public ResponseEntity<List<Order>> getAllOrders(
            @Parameter(description = "ID пользователя", example = "1", required = true)
            @RequestParam Long userId) {
        
        if (userId == null || userId <= 0) {
            throw new ValidationException("ID пользователя должен быть положительным числом");
        }
        
        return ResponseEntity.ok(orderService.getAllOrders(userId));
    }

    @Data
    @Schema(description = "Запрос на создание заказа")
    public static class CreateOrderRequest {
        
        @NotNull(message = "ID пользователя обязателен")
        @Positive(message = "ID пользователя должен быть положительным")
        @Schema(description = "ID пользователя", example = "1", required = true)
        private Long userId;
        
        @NotNull(message = "Сумма заказа обязательна")
        @Positive(message = "Сумма заказа должна быть положительной")
        @Schema(description = "Сумма заказа", example = "500.50", required = true)
        private BigDecimal amount;
    }
}
