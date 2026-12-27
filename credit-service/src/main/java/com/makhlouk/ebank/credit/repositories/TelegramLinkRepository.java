package com.makhlouk.ebank.credit.repositories;

import com.makhlouk.ebank.credit.entities.TelegramLink;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    Optional<TelegramLink> findByClientId(String clientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from TelegramLink l where l.telegramUserId = :telegramUserId")
    Optional<TelegramLink> findForSubmission(long telegramUserId);

    @Modifying
    @Query("delete from TelegramLink l where l.clientId = :clientId")
    void deleteByClientId(String clientId);
}
