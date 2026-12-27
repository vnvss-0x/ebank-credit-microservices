package com.makhlouk.ebank.common.events;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditEvent(
        String eventId,
        Type type,
        String reference,
        String clientId,
        String clientUsername,
        String channel,
        BigDecimal amount,
        int durationMonths,
        String status,
        String reason,
        String decidedBy,
        Instant occurredAt) {

    public enum Type {
        CREDIT_SUBMITTED,
        CREDIT_DECIDED
    }
}
