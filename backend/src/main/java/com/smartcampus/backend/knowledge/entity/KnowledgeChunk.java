package com.smartcampus.backend.knowledge.entity;

import com.smartcampus.backend.common.entity.CreatedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "knowledge_chunks",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_knowledge_chunks_doc_idx",
                columnNames = {"knowledge_document_id", "chunk_index"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class KnowledgeChunk extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "knowledge_document_id", nullable = false)
    private KnowledgeDocument knowledgeDocument;

    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;

    @Column(name = "content_text", nullable = false, columnDefinition = "TEXT")
    private String contentText;

    @Column(name = "page_number")
    private Integer pageNumber;

    @Column(name = "section_title", length = 200)
    private String sectionTitle;

    @Column(name = "external_vector_id", length = 128)
    private String externalVectorId;

    @Column(name = "token_count")
    private Integer tokenCount;
}
