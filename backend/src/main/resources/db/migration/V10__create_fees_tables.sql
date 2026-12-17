CREATE TABLE fee_structures (
    id BIGINT NOT NULL AUTO_INCREMENT,
    program_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_number INT NOT NULL DEFAULT 0,
    fee_category VARCHAR(40) NOT NULL,
    title VARCHAR(120) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    due_date DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_fee_structures PRIMARY KEY (id),
    CONSTRAINT uk_fee_structures_scope UNIQUE (program_id, academic_year_id, semester_number, fee_category),
    CONSTRAINT chk_fee_structures_amount CHECK (amount >= 0 AND semester_number >= 0),
    CONSTRAINT fk_fee_structures_program FOREIGN KEY (program_id) REFERENCES academic_programs (id) ON DELETE RESTRICT,
    CONSTRAINT fk_fee_structures_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_fee_structures_year_active ON fee_structures (academic_year_id, active);

CREATE TABLE student_fees (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    fee_structure_id BIGINT NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_student_fees PRIMARY KEY (id),
    CONSTRAINT uk_student_fees_student_structure UNIQUE (student_id, fee_structure_id),
    CONSTRAINT chk_student_fees_amount CHECK (total_amount >= 0),
    CONSTRAINT fk_student_fees_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_fees_structure FOREIGN KEY (fee_structure_id) REFERENCES fee_structures (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_student_fees_status_due ON student_fees (status, due_date);

CREATE TABLE fee_payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_fee_id BIGINT NOT NULL,
    payment_reference VARCHAR(80) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    payment_status VARCHAR(30) NOT NULL,
    paid_at DATETIME(6) NOT NULL,
    recorded_by_user_id BIGINT NULL,
    remarks VARCHAR(255) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_fee_payments PRIMARY KEY (id),
    CONSTRAINT uk_fee_payments_reference UNIQUE (payment_reference),
    CONSTRAINT chk_fee_payments_amount CHECK (amount > 0),
    CONSTRAINT fk_fee_payments_student_fee FOREIGN KEY (student_fee_id) REFERENCES student_fees (id) ON DELETE RESTRICT,
    CONSTRAINT fk_fee_payments_recorded_by FOREIGN KEY (recorded_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_fee_payments_student_fee_status ON fee_payments (student_fee_id, payment_status);
