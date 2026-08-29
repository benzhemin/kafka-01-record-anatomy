package com.example.orderworkflow.messaging;

import com.example.orderworkflow.event.OrderCreatedEvent;
import java.util.List;
import org.apache.kafka.common.PartitionInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Readiness is useful only when this process can obtain metadata for its required
 * source topic. A TCP-open broker is not enough: missing topic, bad DNS, TLS,
 * authentication, or ACLs must keep the HTTP workload out of Service endpoints.
 */
@Component("kafkaBroker")
class KafkaBrokerHealthIndicator implements HealthIndicator {
    private final KafkaTemplate<String, OrderCreatedEvent> kafka;
    private final String topic;

    KafkaBrokerHealthIndicator(KafkaTemplate<String, OrderCreatedEvent> kafka,
                               @Value("${app.topics.order-created}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public Health health() {
        try {
            List<PartitionInfo> partitions = kafka.partitionsFor(topic);
            if (partitions == null || partitions.isEmpty()) {
                return Health.down().withDetail("topic", topic).withDetail("reason", "no partitions returned").build();
            }
            return Health.up().withDetail("topic", topic).withDetail("partitions", partitions.size()).build();
        } catch (RuntimeException exception) {
            return Health.down(exception).withDetail("topic", topic).build();
        }
    }
}
