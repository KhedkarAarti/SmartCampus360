package com.smartcampus.backend.knowledge.repository;

import com.smartcampus.backend.knowledge.entity.KnowledgeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, Long> {
    Optional<KnowledgeDocument> findByDocumentId(Long documentId);
}
