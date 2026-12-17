CREATE TABLE students (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    enrollment_number VARCHAR(40) NOT NULL,
    admission_date DATE NOT NULL,
    admission_year INT NOT NULL,
    current_program_id BIGINT NOT NULL,
    current_semester_id BIGINT NULL,
    academic_status VARCHAR(30) NOT NULL,
    date_of_birth DATE NULL,
    gender VARCHAR(20) NULL,
    phone VARCHAR(25) NULL,
    address_line1 VARCHAR(200) NULL,
    address_line2 VARCHAR(200) NULL,
    city VARCHAR(80) NULL,
    state VARCHAR(80) NULL,
    postal_code VARCHAR(20) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_students PRIMARY KEY (id),
    CONSTRAINT uk_students_user_id UNIQUE (user_id),
    CONSTRAINT uk_students_enrollment_number UNIQUE (enrollment_number),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_program FOREIGN KEY (current_program_id) REFERENCES academic_programs (id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_semester FOREIGN KEY (current_semester_id) REFERENCES semesters (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_students_program_id ON students (current_program_id);
CREATE INDEX idx_students_semester_id ON students (current_semester_id);
CREATE INDEX idx_students_status ON students (academic_status);

CREATE TABLE student_guardians (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    relationship VARCHAR(50) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    email VARCHAR(150) NULL,
    occupation VARCHAR(100) NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_student_guardians PRIMARY KEY (id),
    CONSTRAINT fk_student_guardians_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_student_guardians_student_id ON student_guardians (student_id);

CREATE TABLE student_enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    program_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    enrollment_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    remarks VARCHAR(255) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_student_enrollments PRIMARY KEY (id),
    CONSTRAINT uk_student_enrollments_student_sem UNIQUE (student_id, semester_id),
    CONSTRAINT fk_student_enrollments_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_enrollments_program FOREIGN KEY (program_id) REFERENCES academic_programs (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_enrollments_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT,
    CONSTRAINT fk_student_enrollments_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_student_enrollments_semester_id ON student_enrollments (semester_id);
CREATE INDEX idx_student_enrollments_academic_year_id ON student_enrollments (academic_year_id);
