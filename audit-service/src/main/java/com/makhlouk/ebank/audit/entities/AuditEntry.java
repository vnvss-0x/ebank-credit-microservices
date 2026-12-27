package com.makhlouk.ebank.audit.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "reference"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class AuditEntry {
    @Id
    private String eventId;
    private String type;
    private String reference;
    private String channel;
    /** client pour un depot, conseiller pour une decision */
    private String actor;
    private BigDecimal amount;
    private int durationMonths;
    private String status;
    @Column(length = 500)
    private String reason;
    private Instant occurredAt;
    private Instant recordedAt;
}
