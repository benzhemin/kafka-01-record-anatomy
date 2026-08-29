package com.example.orderworkflow.event;

import java.math.BigDecimal;
import java.time.Instant;

/** Immutable event contract. Keep it backward-compatible once consumers exist. */
public record OrderCreatedEvent(
        String eventId,
        String orderId,
        String customerId,
        BigDecimal totalAmount,
        Instant occurredAt
) { }
