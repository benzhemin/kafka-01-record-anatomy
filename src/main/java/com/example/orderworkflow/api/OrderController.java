package com.example.orderworkflow.api;

import com.example.orderworkflow.event.OrderCreatedEvent;
import com.example.orderworkflow.idempotency.IdempotencyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {
    private final IdempotencyService idempotencyService;

    public OrderController(IdempotencyService idempotencyService) {
        this.idempotencyService = idempotencyService;
    }

    @PostMapping
    public ResponseEntity<OrderCreatedEvent> create(
            @org.springframework.web.bind.annotation.RequestHeader("Idempotency-Key") String commandKey,
            @org.springframework.web.bind.annotation.RequestHeader("X-Client-Id") String clientId,
            @RequestBody CreateOrderRequest request) {
        OrderCreatedEvent event = idempotencyService.execute(clientId, commandKey, request);
        return ResponseEntity.accepted().body(event);
    }
}
