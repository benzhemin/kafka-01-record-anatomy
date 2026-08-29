package com.example.orderworkflow.messaging;

import com.example.orderworkflow.event.OrderCreatedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InventoryConsumer {
    private final String failOnCustomer;
    private final InventoryReservationService reservations;

    InventoryConsumer(@Value("${app.inventory.fail-on-customer:}") String failOnCustomer,
                      InventoryReservationService reservations) {
        this.failOnCustomer = failOnCustomer;
        this.reservations = reservations;
    }

    @KafkaListener(topics = "${app.topics.order-created}", groupId = "${app.inventory.consumer-group}")
    public void reserveStock(OrderCreatedEvent event) {
        if (!failOnCustomer.isBlank() && failOnCustomer.equals(event.customerId())) {
            throw new IllegalArgumentException("DLT lab: deterministic inventory rejection for " + failOnCustomer);
        }
        InventoryReservationService.ReservationResult result = reservations.reserve(event);
        System.out.printf("Inventory reservation=%s order=%s event=%s%n",
                result, event.orderId(), event.eventId());
    }
}
