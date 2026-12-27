package com.makhlouk.ebank.common.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration(proxyBeanMethods = false)
public class CreditTopicConfig {

    @Bean
    NewTopic creditEvents(
            @Value("${credit.topic}") String name,
            @Value("${credit.topic-partitions:3}") int partitions,
            @Value("${credit.topic-replicas:1}") int replicas) {
        return TopicBuilder.name(name).partitions(partitions).replicas(replicas).build();
    }
}
