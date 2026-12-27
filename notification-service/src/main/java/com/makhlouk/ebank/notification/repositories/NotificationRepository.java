package com.makhlouk.ebank.notification.repositories;

import com.makhlouk.ebank.notification.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, String> {

    List<Notification> findByClientIdOrderByCreatedAtDesc(String clientId);

    @Transactional
    @Modifying
    @Query(value = """
            insert into notification (event_id, client_id, reference, message, created_at)
            values (:eventId, :clientId, :reference, :message, :createdAt)
            on conflict do nothing
            """, nativeQuery = true)
    void insertOnce(String eventId, String clientId, String reference, String message, Instant createdAt);
}
