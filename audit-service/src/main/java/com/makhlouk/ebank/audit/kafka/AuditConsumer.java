package com.makhlouk.ebank.audit.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makhlouk.ebank.audit.entities.AuditEntry;
import com.makhlouk.ebank.audit.repositories.AuditEntryRepository;
import com.makhlouk.ebank.common.events.CreditEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AuditConsumer {

    private final AuditEntryRepository entries;
    private final ObjectMapper json;

    public AuditConsumer(AuditEntryRepository entries, ObjectMapper json) {
        this.entries = entries;
        this.json = json;
    }

    @KafkaListener(topics = "${credit.topic}")
    public void onEvent(String payload) throws JsonProcessingException {
        CreditEvent event = json.readValue(payload, CreditEvent.class);
        String actor = switch (event.type()) {
            case CREDIT_SUBMITTED -> event.clientUsername();
            case CREDIT_DECIDED -> event.decidedBy();
        };
        entries.insertOnce(new AuditEntry(event.eventId(), event.type().name(), event.reference(),
                event.channel(), actor, event.amount(), event.durationMonths(), event.status(),
                event.reason(), event.occurredAt(), Instant.now()));
    }
}
