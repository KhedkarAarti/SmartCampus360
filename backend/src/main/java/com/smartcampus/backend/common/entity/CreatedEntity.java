package com.smartcampus.backend.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Base mapped superclass providing an immutable creation timestamp.
 */
@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
public abstract class CreatedEntity {

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected final void handlePrePersist() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        onBeforePersist();
    }

    protected void onBeforePersist() {
        // Subclasses may override to initialize additional audit fields.
    }
}
