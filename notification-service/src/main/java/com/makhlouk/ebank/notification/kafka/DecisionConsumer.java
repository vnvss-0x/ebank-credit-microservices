package com.makhlouk.ebank.notification.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makhlouk.ebank.common.events.CreditEvent;
import com.makhlouk.ebank.notification.repositories.NotificationRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DecisionConsumer {

    private final NotificationRepository notifications;
    private final ObjectMapper json;

    public DecisionConsumer(NotificationRepository notifications, ObjectMapper json) {
        this.notifications = notifications;
        this.json = json;
    }

    @KafkaListener(topics = "${credit.topic}")
    public void onEvent(String payload) throws JsonProcessingException {
        CreditEvent event = json.readValue(payload, CreditEvent.class);
        if (event.type() != CreditEvent.Type.CREDIT_DECIDED) {
            return;
        }

        String decision = switch (event.status()) {
            case "ACCEPTED" -> "acceptée";
            case "REJECTED" -> "refusée";
            default -> throw new IllegalArgumentException("Statut de décision inconnu");
        };
        String message = "Votre demande %s a été %s. Motif : %s"
                .formatted(event.reference(), decision, event.reason());
        notifications.insertOnce(event.eventId(), event.clientId(), event.reference(), message, event.occurredAt());
    }
}
