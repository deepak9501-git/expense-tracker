package com.expensetracker.repository;

import com.expensetracker.entity.Notification;
import com.expensetracker.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndReadFlagFalse(Long userId);
    boolean existsByUserIdAndTypeAndMessageStartingWith(Long userId, NotificationType type, String messagePrefix);
}
