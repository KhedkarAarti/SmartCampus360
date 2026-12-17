package com.smartcampus.backend.knowledge.repository;

import com.smartcampus.backend.knowledge.entity.RetrievalSource;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RetrievalSourceRepository extends JpaRepository<RetrievalSource, Long> {
    List<RetrievalSource> findByAssistantMessageIdOrderByCitationOrderAsc(Long assistantMessageId);
}
