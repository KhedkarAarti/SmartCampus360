package com.smartcampus.backend.knowledge.repository;

import com.smartcampus.backend.knowledge.entity.AssistantConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssistantConversationRepository extends JpaRepository<AssistantConversation, Long> {
    List<AssistantConversation> findByUserIdOrderByUpdatedAtDesc(Long userId);
}
