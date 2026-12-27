package com.makhlouk.ebank.audit.web;

import com.makhlouk.ebank.audit.entities.AuditEntry;
import com.makhlouk.ebank.audit.repositories.AuditEntryRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AuditController {

    private final AuditEntryRepository entries;

    public AuditController(AuditEntryRepository entries) {
        this.entries = entries;
    }

    @GetMapping("/audit/{reference}")
    @PreAuthorize("hasRole('ADVISOR')")
    public List<AuditEntry> history(@PathVariable String reference) {
        return entries.findByReferenceOrderByOccurredAtAsc(reference);
    }
}
