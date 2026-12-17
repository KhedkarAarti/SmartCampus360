package com.smartcampus.backend.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PreUpdate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Base mapped superclass providing creation and update timestamps.
 */
@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
public abstract class AuditableEntity extends CreatedEntity {

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    protected void onBeforePersist() {
        if (this.updatedAt == null) {
            this.updatedAt = getCreatedAt();
        }
    }

    @PreUpdate
    protected void handlePreUpdate() {
        this.updatedAt = Instant.now();
    }
}
