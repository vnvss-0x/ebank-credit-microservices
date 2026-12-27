package com.makhlouk.ebank.credit.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

/** Limites definies dans config-repo/application.yml. */
@ConfigurationProperties(prefix = "credit")
public record CreditRules(BigDecimal minAmount, BigDecimal maxAmount, int minDuration, int maxDuration) {

    void check(BigDecimal amount, Integer durationMonths) {
        if (amount == null || amount.compareTo(minAmount) < 0 || amount.compareTo(maxAmount) > 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "Le montant doit être compris entre %s et %s DH".formatted(minAmount, maxAmount));
        }
        if (durationMonths == null || durationMonths < minDuration || durationMonths > maxDuration) {
            throw new BusinessException(HttpStatus.BAD_REQUEST,
                    "La durée doit être comprise entre %d et %d mois".formatted(minDuration, maxDuration));
        }
    }
}
