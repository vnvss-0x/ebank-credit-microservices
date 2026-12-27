package com.makhlouk.ebank.telegram.chat;

import java.math.BigDecimal;

public interface CreditGateway {

    String link(long telegramUserId, String code);

    LinkedCustomer linkedCustomer(long telegramUserId);

    String submit(long telegramUserId, BigDecimal amount, int durationMonths, String confirmationId, String linkSession);

    record LinkedCustomer(String name, String linkSession) {
    }

    class RejectedException extends RuntimeException {
        public RejectedException(String message) {
            super(message);
        }
    }
}
