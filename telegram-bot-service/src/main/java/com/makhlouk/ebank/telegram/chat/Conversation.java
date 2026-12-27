package com.makhlouk.ebank.telegram.chat;

import com.makhlouk.ebank.telegram.ai.CreditGuide;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class Conversation {

    private static final Logger LOG = LoggerFactory.getLogger(Conversation.class);
    private static final Duration DRAFT_LIFETIME = Duration.ofMinutes(15);
    private static final String HELP = """
            /credit pour préparer une demande
            /annuler pour abandonner le brouillon
            /aide crédit, /aide Telegram ou /aide suivi pour en savoir plus""";

    private record Draft(String id, String linkSession, BigDecimal amount, Integer months, Instant expiresAt) {

        boolean complete() {
            return amount != null && months != null;
        }
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditGateway credit;
    private final ChatOutput output;
    private final CreditLimits limits;
    private final CreditGuide guide;

    public Conversation(CreditGateway credit, ChatOutput output, CreditLimits limits, CreditGuide guide) {
        this.credit = credit;
        this.output = output;
        this.limits = limits;
        this.guide = guide;
    }

    public void onText(long user, String message) {
        String text = message.strip();
        String[] parts = text.split("\\s+", 2);
        String argument = parts.length == 2 ? parts[1] : "";
        switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "/start" -> start(user, argument);
            case "/credit" -> begin(user);
            case "/annuler" -> cancel(user);
            case "/aide" -> output.send(user, guide.explain(argument));
            default -> collect(user, text);
        }
    }

    public void onButton(long user, String data) {
        Draft draft = currentDraft(user);
        String[] parts = data.split(":", 2);
        if (draft == null || !draft.complete() || parts.length != 2 || !draft.id().equals(parts[1])) {
            output.send(user, "Récapitulatif expiré. Lancez /credit pour recommencer.");
            return;
        }
        switch (parts[0]) {
            case "confirm" -> confirm(user, draft);
            case "cancel" -> cancel(user);
            default -> output.send(user, "Bouton inconnu. Utilisez le récapitulatif en cours.");
        }
    }

    private void start(long user, String code) {
        if (code.isBlank()) {
            output.send(user, "Associez Telegram depuis votre espace client E-Bank.\n\n" + HELP);
            return;
        }
        drafts.remove(user);
        runCreditCall(user, () -> output.send(user, "Compte associé. Bonjour " + credit.link(user, code) + ".\n\n" + HELP));
    }

    private void begin(long user) {
        drafts.remove(user);
        runCreditCall(user, () -> {
            CreditGateway.LinkedCustomer customer = credit.linkedCustomer(user);
            drafts.put(user, new Draft(UUID.randomUUID().toString(), customer.linkSession(),
                    null, null, Instant.now().plus(DRAFT_LIFETIME)));
            output.send(user, "%s, quel montant souhaitez-vous demander, entre %s et %s DH ?"
                    .formatted(customer.name(), limits.minAmount(), limits.maxAmount()));
        });
    }

    private void collect(long user, String text) {
        Draft draft = currentDraft(user);
        if (draft == null) {
            output.send(user, HELP);
        } else if (draft.amount() == null) {
            collectAmount(user, draft, text);
        } else if (draft.months() == null) {
            collectDuration(user, draft, text);
        } else {
            output.send(user, "Utilisez les boutons Confirmer ou Annuler du récapitulatif.");
        }
    }

    private void collectAmount(long user, Draft draft, String text) {
        String number = text.toLowerCase(Locale.ROOT).replaceAll("(dh|mad)$", "")
                .replaceAll("\\h", "").replace(',', '.');
        if (number.matches("\\d{1,9}(\\.\\d{1,2})?")) {
            BigDecimal amount = new BigDecimal(number);
            if (amount.compareTo(limits.minAmount()) >= 0 && amount.compareTo(limits.maxAmount()) <= 0) {
                drafts.put(user, new Draft(draft.id(), draft.linkSession(), amount, null, draft.expiresAt()));
                output.send(user, "Sur combien de mois, entre %d et %d ?"
                        .formatted(limits.minDuration(), limits.maxDuration()));
                return;
            }
        }
        output.send(user, "Montant non valable. Saisissez une somme entre %s et %s DH."
                .formatted(limits.minAmount(), limits.maxAmount()));
    }

    private void collectDuration(long user, Draft draft, String text) {
        String number = text.toLowerCase(Locale.ROOT).replaceFirst("\\s*mois$", "").strip();
        int months = number.matches("\\d{1,3}") ? Integer.parseInt(number) : 0;
        if (months < limits.minDuration() || months > limits.maxDuration()) {
            output.send(user, "Durée non valable. Saisissez entre %d et %d mois."
                    .formatted(limits.minDuration(), limits.maxDuration()));
            return;
        }

        Draft complete = new Draft(draft.id(), draft.linkSession(), draft.amount(), months, draft.expiresAt());
        drafts.put(user, complete);
        output.askConfirmation(user, "Récapitulatif\nMontant : %s DH\nDurée : %d mois\n\nConfirmez-vous cette demande ?"
                .formatted(complete.amount().toPlainString(), months), complete.id());
    }

    private void confirm(long user, Draft draft) {
        if (!drafts.remove(user, draft)) {
            return;
        }
        try {
            String reference = credit.submit(user, draft.amount(), draft.months(), draft.id(), draft.linkSession());
            output.send(user, "Demande enregistrée. Référence : %s\nStatut : En attente".formatted(reference));
        } catch (CreditGateway.RejectedException failure) {
            output.send(user, failure.getMessage());
        } catch (RuntimeException failure) {
            drafts.putIfAbsent(user, draft);
            LOG.warn("Confirmation non acquittée ({})", failure.getClass().getSimpleName());
            output.send(user, "Le service est momentanément indisponible. Réessayez avec le même bouton.");
        }
    }

    private void cancel(long user) {
        output.send(user, drafts.remove(user) == null ? "Aucun brouillon à abandonner." : "Brouillon abandonné.");
    }

    private Draft currentDraft(long user) {
        Instant now = Instant.now();
        drafts.entrySet().removeIf(entry -> !entry.getValue().expiresAt().isAfter(now));
        return drafts.get(user);
    }

    private void runCreditCall(long user, Runnable action) {
        try {
            action.run();
        } catch (CreditGateway.RejectedException failure) {
            output.send(user, failure.getMessage());
        } catch (RuntimeException failure) {
            LOG.warn("Service crédit injoignable ({})", failure.getClass().getSimpleName());
            output.send(user, "Le service de crédit est momentanément indisponible.");
        }
    }
}
