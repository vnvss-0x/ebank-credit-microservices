package com.makhlouk.ebank.credit.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Association entre un compte Telegram et une identite Keycloak verifiee. */
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TelegramLink {
    @Id
    private Long telegramUserId;
    @Column(nullable = false, unique = true)
    private String clientId;
    private String clientUsername;
    private String clientName;
    private Instant linkedAt;
}
