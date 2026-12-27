package com.makhlouk.ebank.audit.repositories;

import com.makhlouk.ebank.audit.entities.AuditEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface AuditEntryRepository extends JpaRepository<AuditEntry, String> {

    List<AuditEntry> findByReferenceOrderByOccurredAtAsc(String reference);

    @Transactional
    @Modifying
    @Query(value = """
            insert into audit_entry (event_id, type, reference, channel, actor, amount, duration_months,
                                     status, reason, occurred_at, recorded_at)
            values (:#{#entry.eventId}, :#{#entry.type}, :#{#entry.reference}, :#{#entry.channel}, :#{#entry.actor},
                    :#{#entry.amount}, :#{#entry.durationMonths}, :#{#entry.status}, :#{#entry.reason},
                    :#{#entry.occurredAt}, :#{#entry.recordedAt})
            on conflict do nothing
            """, nativeQuery = true)
    void insertOnce(AuditEntry entry);
}
