package com.unifan.FullStackTDE.repository;

import com.unifan.FullStackTDE.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.ZonedDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findTop50ByRecipientIdOrderByCreatedAtDesc(Integer recipientId);

    List<Notification> findAllByRecipientIdAndReadFalseOrderByCreatedAtDesc(Integer recipientId);

    long countByRecipientIdAndReadFalse(Integer recipientId);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true, n.readAt = :readAt WHERE n.recipient.id = :recipientId AND n.read = false")
    int markAllAsReadByRecipientId(@Param("recipientId") Integer recipientId, @Param("readAt") ZonedDateTime readAt);
}
