package com.example.orderworkflow.messaging;

import com.example.orderworkflow.event.OrderCreatedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class OrderEventProducer {
    private final KafkaTemplate<String, OrderCreatedEvent> kafka;
    private final String topic;

    public OrderEventProducer(KafkaTemplate<String, OrderCreatedEvent> kafka,
                              @Value("${app.topics.order-created}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    public CompletableFuture<SendResult<String, OrderCreatedEvent>> publish(OrderCreatedEvent event) {
        // orderId is the key: all events for this order retain their partition order.
        return kafka.send(topic, event.orderId(), event);
    }
}
