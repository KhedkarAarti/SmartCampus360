package com.smartcampus.backend.document.entity;

import com.smartcampus.backend.common.entity.CreatedEntity;
import com.smartcampus.backend.user.entity.Role;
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
        name = "document_access",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_document_access_doc_role",
                columnNames = {"document_id", "role_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class DocumentAccess extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "can_view", nullable = false)
    private boolean canView = true;

    @Column(name = "can_download", nullable = false)
    private boolean canDownload = true;
}
