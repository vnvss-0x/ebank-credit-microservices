package com.makhlouk.ebank.credit.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/** Evenement enregistre dans la meme transaction que la demande, publie ensuite sur Kafka. */
@Entity
@Getter @Setter @NoArgsConstructor
public class OutboxEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    @Column(length = 4000)
    private String payload;
    private Instant publishedAt;

    public OutboxEvent(String reference, String payload) {
        this.reference = reference;
        this.payload = payload;
    }
}
