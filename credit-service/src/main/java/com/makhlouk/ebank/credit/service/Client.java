package com.makhlouk.ebank.credit.service;

import org.springframework.security.oauth2.jwt.Jwt;

/** Identite verifiee du client, issue du jeton Keycloak ou de l'association Telegram. */
public record Client(String id, String username, String name) {

    public static Client from(Jwt jwt) {
        return new Client(jwt.getSubject(), jwt.getClaimAsString("preferred_username"), jwt.getClaimAsString("name"));
    }
}
