package com.makhlouk.ebank.telegram.mcp;

import com.makhlouk.ebank.telegram.chat.CreditGateway;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/** Client MCP (Streamable HTTP) de credit-service, authentifie avec le jeton du bot. */
@Component
public class McpCreditGateway implements CreditGateway {

    private static final Logger log = LoggerFactory.getLogger(McpCreditGateway.class);

    private final BotTokenProvider tokens;
    private final ObjectMapper json;
    private final String url;

    public McpCreditGateway(BotTokenProvider tokens, ObjectMapper json,
                            @Value("${mcp.credit-service-url}") String url) {
        this.tokens = tokens;
        this.json = json;
        this.url = url;
    }

    @Override
    public String link(long telegramUserId, String code) {
        return (String) call("linkTelegramAccount", Map.of("telegramUserId", telegramUserId, "code", code)).get("name");
    }

    @Override
    public LinkedCustomer linkedCustomer(long telegramUserId) {
        var customer = call("getLinkedCustomer", Map.of("telegramUserId", telegramUserId));
        return new LinkedCustomer((String) customer.get("name"), (String) customer.get("linkSession"));
    }

    @Override
    public String submit(long telegramUserId, BigDecimal amount, int durationMonths, String confirmationId, String linkSession) {
        return (String) call("submitCreditRequest", Map.of("telegramUserId", telegramUserId, "amount", amount,
                "durationMonths", durationMonths, "confirmationId", confirmationId, "linkSession", linkSession)).get("reference");
    }

    /** Une session courte par appel : le bot demarre et se retablit meme si credit-service est arrete. */
    private Map<?, ?> call(String tool, Map<String, Object> arguments) {
        String token = tokens.token();
        var transport = HttpClientStreamableHttpTransport.builder(url)
                .connectTimeout(Duration.ofSeconds(5))
                .httpRequestCustomizer((request, method, uri, body, context) ->
                        request.setHeader("Authorization", "Bearer " + token))
                .build();
        try (var client = McpClient.sync(transport)
                .clientInfo(new McpSchema.Implementation("telegram-bot", "1.0.0"))
                .initializationTimeout(Duration.ofSeconds(10))
                .requestTimeout(Duration.ofSeconds(15))
                .build()) {
            client.initialize();
            log.debug("Invocation MCP {}", tool);
            var result = client.callTool(new McpSchema.CallToolRequest(tool, arguments));
            String text = result.content().stream()
                    .filter(McpSchema.TextContent.class::isInstance)
                    .map(c -> ((McpSchema.TextContent) c).text())
                    .findFirst().orElse("");
            if (Boolean.TRUE.equals(result.isError())) throw new RejectedException(text);
            return json.readValue(text, Map.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Reponse MCP illisible", e);
        }
    }
}
