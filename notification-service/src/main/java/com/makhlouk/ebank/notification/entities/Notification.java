package com.makhlouk.ebank.notification.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Notification {
    /** Cle primaire = identifiant de l'evenement Kafka : un doublon est impossible en base. */
    @Id
    private String eventId;
    @JsonIgnore
    private String clientId;
    private String reference;
    @Column(length = 700)
    private String message;
    private Instant createdAt;
}
