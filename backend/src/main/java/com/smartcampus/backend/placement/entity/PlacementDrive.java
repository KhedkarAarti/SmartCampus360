package com.smartcampus.backend.placement.entity;

import com.smartcampus.backend.common.entity.AuditableEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "placement_drives")
@Getter
@Setter
@NoArgsConstructor
public class PlacementDrive extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_posting_id", nullable = false)
    private JobPosting jobPosting;

    @Column(name = "drive_name", nullable = false, length = 150)
    private String driveName;

    @Column(name = "drive_date", nullable = false)
    private LocalDate driveDate;

    @Column(name = "registration_opens_at")
    private Instant registrationOpensAt;

    @Column(name = "registration_closes_at")
    private Instant registrationClosesAt;

    @ElementCollection
    @CollectionTable(name = "placement_drive_stages",
            joinColumns = @JoinColumn(name = "placement_drive_id"))
    @OrderColumn(name = "stage_order")
    @Column(name = "stage_name", nullable = false, length = 80)
    private List<String> selectionStages = new ArrayList<>();

    @Column(name = "venue", length = 150)
    private String venue;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 30)
    private DriveMode mode = DriveMode.ON_CAMPUS;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PlacementDriveStatus status = PlacementDriveStatus.SCHEDULED;
}
