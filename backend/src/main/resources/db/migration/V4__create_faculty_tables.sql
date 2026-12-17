CREATE TABLE faculty (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    employee_code VARCHAR(40) NOT NULL,
    department_id BIGINT NOT NULL,
    designation VARCHAR(80) NOT NULL,
    qualification VARCHAR(120) NULL,
    joining_date DATE NOT NULL,
    employment_status VARCHAR(30) NOT NULL,
    phone VARCHAR(25) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_faculty PRIMARY KEY (id),
    CONSTRAINT uk_faculty_user_id UNIQUE (user_id),
    CONSTRAINT uk_faculty_employee_code UNIQUE (employee_code),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_faculty_department_id ON faculty (department_id);
CREATE INDEX idx_faculty_status ON faculty (employment_status);

CREATE TABLE faculty_subjects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    faculty_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_faculty_subjects PRIMARY KEY (id),
    CONSTRAINT uk_faculty_subjects_assignment UNIQUE (faculty_id, subject_id, academic_year_id),
    CONSTRAINT fk_faculty_subjects_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_subjects_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_subjects_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_subjects_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_faculty_subjects_subject_id ON faculty_subjects (subject_id);
CREATE INDEX idx_faculty_subjects_academic_year_id ON faculty_subjects (academic_year_id);

CREATE TABLE faculty_availability (
    id BIGINT NOT NULL AUTO_INCREMENT,
    faculty_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    day_of_week VARCHAR(15) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    remarks VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_faculty_availability PRIMARY KEY (id),
    CONSTRAINT uk_faculty_availability_slot UNIQUE (faculty_id, academic_year_id, day_of_week, start_time, end_time),
    CONSTRAINT chk_faculty_availability_time CHECK (end_time > start_time),
    CONSTRAINT fk_faculty_availability_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE CASCADE,
    CONSTRAINT fk_faculty_availability_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_faculty_availability_year_day ON faculty_availability (academic_year_id, day_of_week);
