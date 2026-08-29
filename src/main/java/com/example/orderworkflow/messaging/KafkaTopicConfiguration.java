package com.example.orderworkflow.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@Profile("local")
class KafkaTopicConfiguration {
    @Bean
    NewTopic orderCreatedTopic(@Value("${app.topics.order-created}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }

    @Bean
    NewTopic orderCreatedDltTopic(@Value("${app.topics.order-created-dlt}") String name) {
        return TopicBuilder.name(name).partitions(3).replicas(1).build();
    }
}
