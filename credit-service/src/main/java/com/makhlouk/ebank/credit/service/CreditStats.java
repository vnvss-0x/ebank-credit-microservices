package com.makhlouk.ebank.credit.service;

/** averageDecisionSeconds est null tant qu'aucune demande n'est traitee sur la periode. */
public record CreditStats(long pending, long accepted, long refused, Long averageDecisionSeconds) {
}
