package com.example.orderworkflow.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class OrderCreatedEventTest {
    @Test
    void keepsTheBusinessFieldsInTheEventContract() {
        OrderCreatedEvent event = new OrderCreatedEvent(
                "event-1", "order-1", "customer-1", new BigDecimal("49.90"), Instant.EPOCH);

        assertEquals("order-1", event.orderId());
        assertEquals(new BigDecimal("49.90"), event.totalAmount());
    }
}
