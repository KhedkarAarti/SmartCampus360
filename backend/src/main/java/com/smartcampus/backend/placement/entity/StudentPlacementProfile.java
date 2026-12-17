package com.smartcampus.backend.placement.entity;

import com.smartcampus.backend.student.entity.Student;
import com.smartcampus.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "student_placement_profiles")
@Getter
@Setter
@NoArgsConstructor
public class StudentPlacementProfile {

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", insertable = false, updatable = false)
    private Student student;

    @Column(name = "cumulative_gpa", precision = 4, scale = 2)
    private BigDecimal cumulativeGpa;

    @Column(name = "active_backlogs", nullable = false)
    private Integer activeBacklogs = 0;

    @jakarta.persistence.ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "verified_by_user_id", nullable = false)
    private User verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;
}
