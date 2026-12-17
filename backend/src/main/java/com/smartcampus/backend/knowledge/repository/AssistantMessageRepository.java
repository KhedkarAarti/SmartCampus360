package com.smartcampus.backend.knowledge.repository;

import com.smartcampus.backend.knowledge.entity.AssistantMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssistantMessageRepository extends JpaRepository<AssistantMessage, Long> {
    List<AssistantMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);
}
