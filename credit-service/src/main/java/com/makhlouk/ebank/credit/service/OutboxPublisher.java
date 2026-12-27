package com.makhlouk.ebank.credit.service;

import com.makhlouk.ebank.credit.entities.OutboxEvent;
import com.makhlouk.ebank.credit.repositories.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class OutboxPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public OutboxPublisher(OutboxRepository outbox, KafkaTemplate<String, String> kafka,
                           @Value("${credit.topic}") String topic) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${credit.outbox.poll-delay-ms:500}")
    @Transactional
    public void publishPending() {
        for (OutboxEvent event : outbox.findTop20ByPublishedAtIsNullOrderById()) {
            try {
                kafka.send(topic, event.getReference(), event.getPayload()).get(18, TimeUnit.SECONDS);
                event.setPublishedAt(Instant.now());
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (ExecutionException | TimeoutException | RuntimeException failure) {
                LOG.warn("Publication de la demande {} reportée ({})",
                        event.getReference(), failure.getClass().getSimpleName());
                return;
            }
        }
    }
}
