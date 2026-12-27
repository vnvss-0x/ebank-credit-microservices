package com.makhlouk.ebank.credit.web;

import com.makhlouk.ebank.credit.service.Client;
import com.makhlouk.ebank.credit.service.TelegramLinkService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/telegram-link")
@PreAuthorize("hasRole('CLIENT')")
public class TelegramLinkController {

    private final TelegramLinkService service;
    private final String botUsername;

    public TelegramLinkController(TelegramLinkService service, @Value("${telegram.bot-username:}") String botUsername) {
        this.service = service;
        this.botUsername = botUsername;
    }

    public record LinkStatus(boolean linked, Instant linkedAt) { }

    public record LinkCode(String code, Instant expiresAt, String botUsername) { }

    @GetMapping
    public LinkStatus status(@AuthenticationPrincipal Jwt jwt) {
        return service.linkOf(jwt.getSubject())
                .map(l -> new LinkStatus(true, l.getLinkedAt()))
                .orElse(new LinkStatus(false, null));
    }

    @PostMapping("/code")
    public LinkCode newCode(@AuthenticationPrincipal Jwt jwt) {
        var code = service.newCode(Client.from(jwt));
        return new LinkCode(code.getCode(), code.getExpiresAt(), botUsername);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt) {
        service.unlink(jwt.getSubject());
    }
}
