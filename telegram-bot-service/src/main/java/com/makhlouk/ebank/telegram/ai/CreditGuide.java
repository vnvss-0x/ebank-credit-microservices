package com.makhlouk.ebank.telegram.ai;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CreditGuide {

    private static final Logger LOG = LoggerFactory.getLogger(CreditGuide.class);
    private static final String MENU = "Essayez /aide crédit, /aide Telegram ou /aide suivi.";
    private static final String INSTRUCTIONS = """
            Vous aidez un utilisateur de l’application de démonstration E-Bank Credit.
            Reformulez uniquement les étapes fournies en français simple, en trois phrases au maximum.
            Gardez les commandes intactes. Ne promettez aucun taux, résultat ou délai.
            """;

    private final RestClient groq;
    private final String apiKey;
    private final String model;

    public CreditGuide(@Value("${groq.api-key:}") String apiKey,
                       @Value("${groq.model:openai/gpt-oss-20b}") String model) {
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(6));
        this.groq = RestClient.builder().requestFactory(factory).baseUrl("https://api.groq.com/openai/v1").build();
        this.apiKey = apiKey;
        this.model = model;
    }

    public String explain(String topic) {
        String facts = switch (topic.strip().toLowerCase(Locale.ROOT)) {
            case "credit", "crédit" -> "Après l’association Telegram, lancez /credit. Saisissez le montant puis la durée. "
                    + "Vérifiez le récapitulatif et appuyez sur Confirmer pour recevoir la référence.";
            case "telegram", "association" -> "Connectez-vous à l’espace client Angular. Ouvrez Telegram et générez un code. "
                    + "Envoyez au bot la commande /start suivie de ce code.";
            case "suivi", "décision", "decision" -> "Retrouvez vos demandes et leur référence dans l’espace client Angular. "
                    + "La décision et son motif sont visibles dans les notifications.";
            default -> null;
        };
        if (facts == null) {
            return MENU;
        }
        if (apiKey.isBlank()) {
            return facts;
        }

        var messages = List.of(
                Map.of("role", "system", "content", INSTRUCTIONS),
                Map.of("role", "user", "content", facts));
        try {
            JsonNode response = groq.post().uri("/chat/completions")
                    .headers(headers -> headers.setBearerAuth(apiKey))
                    .body(Map.of("model", model, "messages", messages, "max_completion_tokens", 350))
                    .retrieve().body(JsonNode.class);
            String answer = response == null ? "" : response.path("choices").path(0)
                    .path("message").path("content").asText("").strip();
            return answer.isEmpty() || answer.length() > 1200 ? facts : answer;
        } catch (RestClientException failure) {
            LOG.warn("Aide Groq indisponible ({})", failure.getClass().getSimpleName());
            return facts;
        }
    }
}
