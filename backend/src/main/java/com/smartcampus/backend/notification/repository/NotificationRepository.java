package com.smartcampus.backend.notification.repository;

import com.smartcampus.backend.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByTargetRoleIdOrderByCreatedAtDesc(Long roleId);
}
