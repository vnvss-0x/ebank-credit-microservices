package com.makhlouk.ebank.credit.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Code a usage unique genere depuis une session Angular authentifiee. */
@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class TelegramLinkCode {
    @Id
    private String code;
    @Column(nullable = false, unique = true)
    private String clientId;
    private String clientUsername;
    private String clientName;
    private Instant expiresAt;
}
