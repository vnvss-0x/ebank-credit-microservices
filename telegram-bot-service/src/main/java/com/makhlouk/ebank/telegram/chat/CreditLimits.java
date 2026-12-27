package com.makhlouk.ebank.telegram.chat;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** Memes limites que credit-service, pour corriger la saisie tout de suite. credit-service reste seul juge. */
@ConfigurationProperties(prefix = "credit")
public record CreditLimits(BigDecimal minAmount, BigDecimal maxAmount, int minDuration, int maxDuration) {
}
