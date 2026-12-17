CREATE TABLE companies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    industry VARCHAR(100) NOT NULL,
    website VARCHAR(255) NULL,
    location VARCHAR(150) NULL,
    contact_name VARCHAR(120) NULL,
    contact_email VARCHAR(150) NULL,
    contact_phone VARCHAR(30) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_companies PRIMARY KEY (id),
    CONSTRAINT uk_companies_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_postings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    company_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    job_title VARCHAR(150) NOT NULL,
    job_description TEXT NOT NULL,
    min_cgpa DECIMAL(4,2) NULL,
    max_active_backlogs INT NOT NULL DEFAULT 0,
    salary_min_lpa DECIMAL(8,2) NULL,
    salary_max_lpa DECIMAL(8,2) NULL,
    location VARCHAR(150) NULL,
    application_deadline DATETIME(6) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_job_postings PRIMARY KEY (id),
    CONSTRAINT chk_job_postings_backlogs CHECK (max_active_backlogs >= 0),
    CONSTRAINT fk_job_postings_company FOREIGN KEY (company_id) REFERENCES companies (id) ON DELETE RESTRICT,
    CONSTRAINT fk_job_postings_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_job_postings_company_status ON job_postings (company_id, status);
CREATE INDEX idx_job_postings_deadline ON job_postings (application_deadline);

CREATE TABLE placement_drives (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_posting_id BIGINT NOT NULL,
    drive_name VARCHAR(150) NOT NULL,
    drive_date DATE NOT NULL,
    venue VARCHAR(150) NULL,
    mode VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_placement_drives PRIMARY KEY (id),
    CONSTRAINT fk_placement_drives_job FOREIGN KEY (job_posting_id) REFERENCES job_postings (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_placement_drives_job_date ON placement_drives (job_posting_id, drive_date);

CREATE TABLE placement_applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_posting_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    stage VARCHAR(30) NOT NULL,
    applied_at DATETIME(6) NOT NULL,
    remarks VARCHAR(255) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_placement_applications PRIMARY KEY (id),
    CONSTRAINT uk_placement_applications_job_student UNIQUE (job_posting_id, student_id),
    CONSTRAINT fk_placement_applications_job FOREIGN KEY (job_posting_id) REFERENCES job_postings (id) ON DELETE RESTRICT,
    CONSTRAINT fk_placement_applications_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_placement_applications_student_stage ON placement_applications (student_id, stage);

CREATE TABLE placement_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    application_id BIGINT NOT NULL,
    placement_drive_id BIGINT NULL,
    offered_ctc_lpa DECIMAL(8,2) NOT NULL,
    offer_status VARCHAR(30) NOT NULL,
    offer_date DATE NOT NULL,
    joining_date DATE NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_placement_results PRIMARY KEY (id),
    CONSTRAINT uk_placement_results_application UNIQUE (application_id),
    CONSTRAINT chk_placement_results_ctc CHECK (offered_ctc_lpa >= 0),
    CONSTRAINT fk_placement_results_application FOREIGN KEY (application_id) REFERENCES placement_applications (id) ON DELETE RESTRICT,
    CONSTRAINT fk_placement_results_drive FOREIGN KEY (placement_drive_id) REFERENCES placement_drives (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_placement_results_offer_status ON placement_results (offer_status);
