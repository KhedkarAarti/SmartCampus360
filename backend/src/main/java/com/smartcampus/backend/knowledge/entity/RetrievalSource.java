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

import java.math.BigDecimal;

@Entity
@Table(
        name = "retrieval_sources",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_retrieval_sources_msg_chunk",
                columnNames = {"assistant_message_id", "knowledge_chunk_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class RetrievalSource extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "assistant_message_id", nullable = false)
    private AssistantMessage assistantMessage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "knowledge_chunk_id", nullable = false)
    private KnowledgeChunk knowledgeChunk;

    @Column(name = "relevance_score", precision = 5, scale = 4)
    private BigDecimal relevanceScore;

    @Column(name = "citation_order", nullable = false)
    private Integer citationOrder = 1;
}
