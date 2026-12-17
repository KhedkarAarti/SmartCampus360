package com.smartcampus.backend.knowledge.repository;

import com.smartcampus.backend.knowledge.entity.KnowledgeChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {
    List<KnowledgeChunk> findByKnowledgeDocumentIdOrderByChunkIndexAsc(Long knowledgeDocumentId);
}
