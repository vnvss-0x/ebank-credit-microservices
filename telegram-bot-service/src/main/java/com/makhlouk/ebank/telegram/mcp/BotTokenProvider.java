package com.makhlouk.ebank.telegram.mcp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Jeton Keycloak du compte de service telegram-bot (client credentials), garde jusqu'a son expiration. */
@Component
public class BotTokenProvider {

    private final RestClient http = RestClient.create();
    private final String tokenUri;
    private final String clientId;
    private final String clientSecret;
    private String token;
    private Instant expiresAt = Instant.MIN;

    public BotTokenProvider(@Value("${keycloak.token-uri}") String tokenUri,
                            @Value("${keycloak.client-id}") String clientId,
                            @Value("${keycloak.client-secret}") String clientSecret) {
        this.tokenUri = tokenUri;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String token() {
        if (Instant.now().isAfter(expiresAt)) {
            var form = new LinkedMultiValueMap<>(Map.of(
                    "grant_type", List.of("client_credentials"),
                    "client_id", List.of(clientId),
                    "client_secret", List.of(clientSecret)));
            Map<?, ?> response = http.post().uri(tokenUri).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form).retrieve().body(Map.class);
            token = (String) response.get("access_token");
            expiresAt = Instant.now().plusSeconds(((Number) response.get("expires_in")).longValue() - 30);
        }
        return token;
    }
}
