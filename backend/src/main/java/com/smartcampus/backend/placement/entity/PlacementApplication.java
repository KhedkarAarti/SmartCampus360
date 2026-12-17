package com.smartcampus.backend.placement.entity;

import com.smartcampus.backend.common.entity.AuditableEntity;
import com.smartcampus.backend.student.entity.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "placement_applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_placement_applications_job_student",
                columnNames = {"job_posting_id", "student_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class PlacementApplication extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_posting_id", nullable = false)
    private JobPosting jobPosting;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "placement_drive_id")
    private PlacementDrive placementDrive;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false, length = 30)
    private ApplicationStage stage = ApplicationStage.APPLIED;

    @Column(name = "applied_at", nullable = false)
    private Instant appliedAt;

    @Column(name = "remarks", length = 255)
    private String remarks;

    @Column(name = "current_selection_stage", length = 80)
    private String currentSelectionStage;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;
}
