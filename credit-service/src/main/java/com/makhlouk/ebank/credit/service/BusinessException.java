package com.makhlouk.ebank.credit.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Erreur metier : code HTTP pour Angular, message seul pour les outils MCP. */
public class BusinessException extends ResponseStatusException {

    public BusinessException(HttpStatus status, String message) {
        super(status, message);
    }

    @Override
    public String getMessage() {
        return getReason();
    }
}
