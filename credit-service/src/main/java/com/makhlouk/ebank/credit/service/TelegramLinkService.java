package com.makhlouk.ebank.credit.service;

import com.makhlouk.ebank.credit.entities.TelegramLink;
import com.makhlouk.ebank.credit.entities.TelegramLinkCode;
import com.makhlouk.ebank.credit.repositories.TelegramLinkCodeRepository;
import com.makhlouk.ebank.credit.repositories.TelegramLinkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional
public class TelegramLinkService {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final Duration VALIDITY = Duration.ofMinutes(10);

    private final TelegramLinkRepository links;
    private final TelegramLinkCodeRepository codes;
    private final SecureRandom random = new SecureRandom();

    public TelegramLinkService(TelegramLinkRepository links, TelegramLinkCodeRepository codes) {
        this.links = links;
        this.codes = codes;
    }

    public TelegramLinkCode newCode(Client client) {
        codes.deleteByClientId(client.id());
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 10; i++) code.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        return codes.save(new TelegramLinkCode(code.toString(), client.id(), client.username(), client.name(),
                Instant.now().plus(VALIDITY)));
    }

    public Client link(long telegramUserId, String code) {
        TelegramLinkCode found = codes.findById(code == null ? "" : code.strip().toUpperCase(Locale.ROOT))
                .filter(c -> c.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(TelegramLinkService::invalidCode);
        if (codes.consume(found.getCode(), Instant.now()) == 0) throw invalidCode();
        var existing = links.findForSubmission(telegramUserId);
        if (existing.isPresent()) {
            var linked = existing.get();
            if (!linked.getClientId().equals(found.getClientId())) {
                throw new BusinessException(HttpStatus.CONFLICT, "Dissociez ce compte Telegram avant de le réassocier");
            }
            return new Client(linked.getClientId(), linked.getClientUsername(), linked.getClientName());
        }
        links.deleteByClientId(found.getClientId());
        links.save(new TelegramLink(telegramUserId, found.getClientId(), found.getClientUsername(),
                found.getClientName(), Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MICROS)));
        return new Client(found.getClientId(), found.getClientUsername(), found.getClientName());
    }

    public void unlink(String clientId) {
        codes.deleteByClientId(clientId);
        links.deleteByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public Optional<TelegramLink> linkOf(String clientId) {
        return links.findByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public Client clientOf(long telegramUserId) {
        return links.findById(telegramUserId)
                .map(l -> new Client(l.getClientId(), l.getClientUsername(), l.getClientName()))
                .orElseThrow(() -> new BusinessException(HttpStatus.FORBIDDEN,
                        "Ce compte Telegram n'est pas associé à un client E-Bank"));
    }

    @Transactional(readOnly = true)
    public LinkedClient linkedClient(long telegramUserId) {
        var link = links.findById(telegramUserId).orElseThrow(TelegramLinkService::unlinked);
        return new LinkedClient(link.getClientName(), link.getLinkedAt().toString());
    }

    public Client clientForSubmission(long telegramUserId, String session) {
        var link = links.findForSubmission(telegramUserId)
                .filter(current -> current.getLinkedAt().toString().equals(session))
                .orElseThrow(TelegramLinkService::unlinked);
        return new Client(link.getClientId(), link.getClientUsername(), link.getClientName());
    }

    public record LinkedClient(String name, String linkSession) {
    }

    private static BusinessException unlinked() {
        return new BusinessException(HttpStatus.FORBIDDEN, "Association Telegram absente ou modifiée");
    }

    private static BusinessException invalidCode() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "Code d'association invalide ou expiré");
    }
}
