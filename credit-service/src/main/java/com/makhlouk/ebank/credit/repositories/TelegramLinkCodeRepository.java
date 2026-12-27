package com.makhlouk.ebank.credit.repositories;

import com.makhlouk.ebank.credit.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, String> {
    @Modifying
    @Query("delete from TelegramLinkCode c where c.clientId = :clientId")
    void deleteByClientId(String clientId);

    /** Suppression atomique : un code ne sert qu'une fois. */
    @Modifying
    @Query("delete from TelegramLinkCode c where c.code = :code and c.expiresAt > :now")
    int consume(String code, Instant now);
}
