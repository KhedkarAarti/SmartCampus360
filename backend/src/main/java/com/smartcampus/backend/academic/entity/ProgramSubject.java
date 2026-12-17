package com.smartcampus.backend.academic.entity;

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
        name = "program_subjects",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_program_subjects_prog_subj_sem",
                columnNames = {"program_id", "subject_id", "semester_number"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class ProgramSubject extends CreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    private AcademicProgram program;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "semester_number", nullable = false)
    private Integer semesterNumber;

    @Column(name = "is_mandatory", nullable = false)
    private boolean mandatory = true;
}
