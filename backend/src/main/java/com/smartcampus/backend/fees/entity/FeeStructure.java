package com.smartcampus.backend.fees.entity;

import com.smartcampus.backend.academic.entity.AcademicProgram;
import com.smartcampus.backend.academic.entity.AcademicYear;
import com.smartcampus.backend.common.entity.AuditableEntity;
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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
        name = "fee_structures",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_fee_structures_scope",
                columnNames = {"program_id", "academic_year_id", "semester_number", "fee_category"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class FeeStructure extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private AcademicProgram program;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "semester_number", nullable = false)
    private Integer semesterNumber = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_category", nullable = false, length = 40)
    private FeeCategory feeCategory;

    @Column(name = "applicable_student_category", nullable = false, length = 40)
    private String applicableStudentCategory = "ALL";

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    @Column(name = "amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
