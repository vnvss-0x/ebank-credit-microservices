package com.makhlouk.ebank.telegram.telegram;

import com.makhlouk.ebank.telegram.chat.Conversation;
import com.makhlouk.ebank.telegram.telegram.TelegramApi.Update;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Lit les messages par long polling : aucune URL publique n'est necessaire. */
@Component
public class TelegramPoller {

    private static final Logger log = LoggerFactory.getLogger(TelegramPoller.class);

    private final TelegramApi api;
    private final Conversation conversation;
    private final boolean enabled;
    private volatile boolean running;

    public TelegramPoller(TelegramApi api, Conversation conversation, @Value("${telegram.bot-token}") String token) {
        this.api = api;
        this.conversation = conversation;
        this.enabled = !token.isBlank();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!enabled) {
            log.warn("TELEGRAM_BOT_TOKEN absent : le chatbot est inactif (voir .env.example)");
            return;
        }
        running = true;
        Thread.ofPlatform().daemon().name("telegram-poller").start(this::poll);
    }

    @PreDestroy
    void stop() {
        running = false;
    }

    private void poll() {
        log.info("Écoute des messages privés Telegram");
        long offset = 0;
        while (running) {
            try {
                for (Update update : api.updates(offset)) {
                    offset = update.id() + 1;
                    handle(update);
                }
            } catch (RuntimeException e) {
                // le message de l'exception contient l'URL, donc le jeton du bot : ne pas le journaliser
                log.warn("Telegram injoignable ({}), nouvel essai", e.getClass().getSimpleName());
                pause();
            }
        }
    }

    private void handle(Update update) {
        try {
            if (update.callbackQuery() != null) {
                var callback = update.callbackQuery();
                if (callback.message() == null || callback.data() == null
                        || !"private".equals(callback.message().chat().type())
                        || callback.message().chat().id() != callback.from().id()) {
                    return;
                }
                try {
                    api.acknowledge(callback);
                } catch (RuntimeException failure) {
                    log.debug("Bouton Telegram non acquitté ({})", failure.getClass().getSimpleName());
                }
                conversation.onButton(callback.from().id(), callback.data());
            } else if (update.message() != null && update.message().text() != null
                    && update.message().from() != null && "private".equals(update.message().chat().type())) {
                conversation.onText(update.message().from().id(), update.message().text());
            }
        } catch (RuntimeException e) {
            log.error("Message {} non traite ({})", update.id(), e.getClass().getSimpleName());
        }
    }

    private void pause() {
        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            running = false;
        }
    }
}
