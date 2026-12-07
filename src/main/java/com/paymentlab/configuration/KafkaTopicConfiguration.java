package com.paymentlab.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class KafkaTopicConfiguration {

    @Bean
    public NewTopic paymentEventsTopic(PaymentLabProperties properties) {
        return TopicBuilder.name(properties.events().topic())
                .partitions(properties.events().partitions())
                .replicas(1)
                .build();
    }
}
