package com.makhlouk.ebank.credit.repositories;

import com.makhlouk.ebank.credit.entities.CreditRequest;
import com.makhlouk.ebank.credit.entities.CreditStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {

    Optional<CreditRequest> findByReference(String reference);

    /** Verrou : deux conseillers ne peuvent pas traiter la meme demande en meme temps. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from CreditRequest r where r.reference = :reference")
    Optional<CreditRequest> findForDecision(String reference);

    Optional<CreditRequest> findByConfirmationId(String confirmationId);

    List<CreditRequest> findByClientIdOrderByCreatedAtDesc(String clientId);

    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(Instant from, Instant to);

    @Query("""
            select r.status as status, count(r) as total, coalesce(sum(r.decisionDelaySeconds), 0) as delaySeconds
            from CreditRequest r where r.createdAt >= :from and r.createdAt < :to group by r.status""")
    List<StatusCount> countByStatus(Instant from, Instant to);

    interface StatusCount {
        CreditStatus getStatus();
        long getTotal();
        long getDelaySeconds();
    }
}
