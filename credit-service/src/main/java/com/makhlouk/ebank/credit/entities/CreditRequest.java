package com.makhlouk.ebank.credit.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonIgnore
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private String reference;
    /** claim sub du compte Keycloak */
    @Column(nullable = false, updatable = false)
    @JsonIgnore
    private String clientId;
    private String clientUsername;
    private String clientName;
    @Enumerated(EnumType.STRING)
    private Channel channel;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    private int durationMonths;
    @Enumerated(EnumType.STRING)
    private CreditStatus status;
    private Instant createdAt;
    private Instant decidedAt;
    private Long decisionDelaySeconds;
    @Column(length = 500)
    private String reason;
    private String decidedBy;
    /** identifiant de la confirmation Telegram : un renvoi ne cree pas de doublon */
    @Column(unique = true, updatable = false)
    @JsonIgnore
    private String confirmationId;
}
