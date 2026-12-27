package com.makhlouk.ebank.common.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class KeycloakJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Set<String> KNOWN_ROLES = Set.of("CLIENT", "ADVISOR", "TELEGRAM_BOT");

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Object realmAccess = jwt.getClaims().get("realm_access");
        Object roles = realmAccess instanceof java.util.Map<?, ?> realm ? realm.get("roles") : null;
        Collection<?> realmRoles = roles instanceof Collection<?> entries ? entries : List.of();
        String client = jwt.getClaimAsString("azp");
        var authorities = realmRoles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(KNOWN_ROLES::contains)
                .filter(role -> "TELEGRAM_BOT".equals(role) ? "telegram-bot".equals(client) : "ebank-front".equals(client))
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        return new JwtAuthenticationToken(jwt, authorities);
    }
}
