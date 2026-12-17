package com.smartcampus.backend.document.repository;

import com.smartcampus.backend.document.entity.Document;
import com.smartcampus.backend.document.entity.DocumentCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    Optional<Document> findByStorageKey(String storageKey);
    List<Document> findByDocumentCategory(DocumentCategory category);
}
