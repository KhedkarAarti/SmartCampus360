ALTER TABLE companies
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN registration_number VARCHAR(80) NULL;

CREATE UNIQUE INDEX uk_companies_registration_number
    ON companies (registration_number);

ALTER TABLE job_postings
    ADD COLUMN job_type VARCHAR(30) NOT NULL DEFAULT 'FULL_TIME',
    ADD COLUMN required_skills TEXT NULL,
    ADD COLUMN eligibility_criteria TEXT NULL;

CREATE TABLE job_eligible_departments (
    job_posting_id BIGINT NOT NULL,
    department_id BIGINT NOT NULL,
    CONSTRAINT pk_job_eligible_departments PRIMARY KEY (job_posting_id, department_id),
    CONSTRAINT fk_job_eligible_departments_job FOREIGN KEY (job_posting_id)
        REFERENCES job_postings (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_eligible_departments_department FOREIGN KEY (department_id)
        REFERENCES departments (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_eligible_programs (
    job_posting_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    CONSTRAINT pk_job_eligible_programs PRIMARY KEY (job_posting_id, program_id),
    CONSTRAINT fk_job_eligible_programs_job FOREIGN KEY (job_posting_id)
        REFERENCES job_postings (id) ON DELETE CASCADE,
    CONSTRAINT fk_job_eligible_programs_program FOREIGN KEY (program_id)
        REFERENCES academic_programs (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE placement_drives
    ADD COLUMN registration_opens_at DATETIME(6) NULL,
    ADD COLUMN registration_closes_at DATETIME(6) NULL;

CREATE TABLE placement_drive_stages (
    placement_drive_id BIGINT NOT NULL,
    stage_order INT NOT NULL,
    stage_name VARCHAR(80) NOT NULL,
    CONSTRAINT pk_placement_drive_stages PRIMARY KEY (placement_drive_id, stage_order),
    CONSTRAINT uk_placement_drive_stage_name UNIQUE (placement_drive_id, stage_name),
    CONSTRAINT fk_placement_drive_stages_drive FOREIGN KEY (placement_drive_id)
        REFERENCES placement_drives (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE placement_applications
    ADD COLUMN placement_drive_id BIGINT NULL,
    ADD COLUMN current_selection_stage VARCHAR(80) NULL,
    ADD CONSTRAINT fk_placement_applications_drive FOREIGN KEY (placement_drive_id)
        REFERENCES placement_drives (id) ON DELETE SET NULL;

CREATE TABLE placement_application_history (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    previous_stage VARCHAR(30) NULL,
    new_stage VARCHAR(30) NOT NULL,
    selection_stage VARCHAR(80) NULL,
    modified_by_user_id BIGINT NOT NULL,
    modified_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reason VARCHAR(255) NULL,
    CONSTRAINT pk_placement_application_history PRIMARY KEY (id),
    CONSTRAINT fk_placement_application_history_application FOREIGN KEY (application_id)
        REFERENCES placement_applications (id) ON DELETE RESTRICT,
    CONSTRAINT fk_placement_application_history_user FOREIGN KEY (modified_by_user_id)
        REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_placement_application_history_application
    ON placement_application_history (application_id, modified_at);

CREATE TABLE student_placement_profiles (
    student_id BIGINT NOT NULL,
    cumulative_gpa DECIMAL(4,2) NULL,
    active_backlogs INT NOT NULL DEFAULT 0,
    verified_by_user_id BIGINT NOT NULL,
    verified_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_student_placement_profiles PRIMARY KEY (student_id),
    CONSTRAINT chk_student_placement_profiles_gpa
        CHECK (cumulative_gpa IS NULL OR (cumulative_gpa >= 0 AND cumulative_gpa <= 10)),
    CONSTRAINT chk_student_placement_profiles_backlogs CHECK (active_backlogs >= 0),
    CONSTRAINT fk_student_placement_profiles_student FOREIGN KEY (student_id)
        REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_placement_profiles_user FOREIGN KEY (verified_by_user_id)
        REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
