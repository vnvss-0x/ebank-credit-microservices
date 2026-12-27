package com.makhlouk.ebank.credit.service;

import com.makhlouk.ebank.common.events.CreditEvent;
import com.makhlouk.ebank.credit.entities.Channel;
import com.makhlouk.ebank.credit.entities.CreditRequest;
import com.makhlouk.ebank.credit.entities.CreditStatus;
import com.makhlouk.ebank.credit.entities.OutboxEvent;
import com.makhlouk.ebank.credit.repositories.CreditRequestRepository;
import com.makhlouk.ebank.credit.repositories.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

/** Regles communes aux deux canaux : Angular (REST) et Telegram (MCP) passent par les memes methodes. */
@Service
@Transactional
public class CreditRequestService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final CreditRequestRepository requests;
    private final OutboxRepository outbox;
    private final CreditRules rules;
    private final ObjectMapper json;

    public CreditRequestService(CreditRequestRepository requests, OutboxRepository outbox,
                                CreditRules rules, ObjectMapper json) {
        this.requests = requests;
        this.outbox = outbox;
        this.rules = rules;
        this.json = json;
    }

    public CreditRequest submit(Client client, Channel channel, BigDecimal amount, Integer durationMonths,
                                String confirmationId) {
        rules.check(amount, durationMonths);
        String requestKey = submissionKey(client, channel, confirmationId);
        if (requestKey != null) {
            var existing = requests.findByConfirmationId(requestKey);
            if (existing.isPresent()) {
                CreditRequest previous = existing.get();
                if (previous.getAmount().compareTo(amount) != 0 || previous.getDurationMonths() != durationMonths) {
                    throw new BusinessException(HttpStatus.CONFLICT, "Cette confirmation a déjà été utilisée");
                }
                return previous;
            }
        }
        Instant now = Instant.now();
        CreditRequest request = requests.save(CreditRequest.builder()
                .reference(newReference(now))
                .clientId(client.id())
                .clientUsername(client.username())
                .clientName(client.name())
                .channel(channel)
                .amount(amount)
                .durationMonths(durationMonths)
                .status(CreditStatus.PENDING)
                .createdAt(now)
                .confirmationId(requestKey)
                .build());
        record(CreditEvent.Type.CREDIT_SUBMITTED, request, now);
        return request;
    }

    public CreditRequest decide(String reference, boolean accepted, String reason, String advisor) {
        if (reason == null || reason.isBlank() || reason.length() > 500) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Saisissez un motif de 500 caractères maximum");
        }
        CreditRequest request = requests.findForDecision(reference).orElseThrow(CreditRequestService::notFound);
        if (request.getStatus() != CreditStatus.PENDING) {
            throw new BusinessException(HttpStatus.CONFLICT, "La demande " + reference + " est déjà traitée");
        }
        Instant now = Instant.now();
        request.setStatus(accepted ? CreditStatus.ACCEPTED : CreditStatus.REJECTED);
        request.setReason(reason.strip());
        request.setDecidedBy(advisor);
        request.setDecidedAt(now);
        request.setDecisionDelaySeconds(Duration.between(request.getCreatedAt(), now).toSeconds());
        record(CreditEvent.Type.CREDIT_DECIDED, request, now);
        return request;
    }

    @Transactional(readOnly = true)
    public CreditRequest get(String reference) {
        return requests.findByReference(reference).orElseThrow(CreditRequestService::notFound);
    }

    /** Un client n'accede qu'a ses propres demandes. */
    @Transactional(readOnly = true)
    public CreditRequest getOwned(String reference, String clientId) {
        CreditRequest request = get(reference);
        if (!request.getClientId().equals(clientId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "Cette demande appartient à un autre client");
        }
        return request;
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> ownedBy(String clientId) {
        return requests.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> submittedBetween(Instant from, Instant to) {
        validatePeriod(from, to);
        return requests.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(from, to);
    }

    @Transactional(readOnly = true)
    public CreditStats stats(Instant from, Instant to) {
        validatePeriod(from, to);
        long pending = 0;
        long accepted = 0;
        long refused = 0;
        long delay = 0;
        for (var row : requests.countByStatus(from, to)) {
            switch (row.getStatus()) {
                case PENDING -> pending = row.getTotal();
                case ACCEPTED -> accepted = row.getTotal();
                case REJECTED -> refused = row.getTotal();
            }
            delay += row.getDelaySeconds();
        }
        long decided = accepted + refused;
        return new CreditStats(pending, accepted, refused, decided == 0 ? null : delay / decided);
    }

    private static void validatePeriod(Instant from, Instant to) {
        if (!from.isBefore(to)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "La date de début doit précéder la date de fin");
        }
    }

    private static String submissionKey(Client client, Channel channel, String confirmationId) {
        if (confirmationId == null && channel == Channel.ANGULAR) {
            return null;
        }
        if (confirmationId == null || !confirmationId.matches("[a-zA-Z0-9_-]{1,80}")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Identifiant de confirmation invalide");
        }
        return channel.name() + ":" + client.id() + ":" + confirmationId;
    }

    private void record(CreditEvent.Type type, CreditRequest r, Instant now) {
        var event = new CreditEvent(UUID.randomUUID().toString(), type, r.getReference(), r.getClientId(),
                r.getClientUsername(), r.getChannel().name(), r.getAmount(), r.getDurationMonths(),
                r.getStatus().name(), r.getReason(), r.getDecidedBy(), now);
        try {
            outbox.save(new OutboxEvent(r.getReference(), json.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String newReference(Instant now) {
        return "CR-" + DAY.format(now) + "-" + UUID.randomUUID().toString().replace("-", "").toUpperCase(java.util.Locale.ROOT);
    }

    private static BusinessException notFound() {
        return new BusinessException(HttpStatus.NOT_FOUND, "Demande introuvable");
    }
}
