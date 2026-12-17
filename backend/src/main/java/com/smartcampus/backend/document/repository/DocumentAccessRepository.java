package com.smartcampus.backend.document.repository;

import com.smartcampus.backend.document.entity.DocumentAccess;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentAccessRepository extends JpaRepository<DocumentAccess, Long> {
    List<DocumentAccess> findByDocumentId(Long documentId);
    List<DocumentAccess> findByRoleIdAndCanViewTrue(Long roleId);
}
