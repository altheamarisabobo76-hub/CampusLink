package com.campuslink.repository;

import com.campuslink.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop100ByUserIdOrderByCreatedAtDesc(Long userId);

    long countByUserIdAndReadFalse(Long userId);

    List<Notification> findByUserIdAndReadFalseOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Query("update Notification n set n.read = true, n.readAt = CURRENT_TIMESTAMP where n.user.id = :userId and n.read = false")
    int markAllRead(@Param("userId") Long userId);

    void deleteByUserId(Long userId);
}
