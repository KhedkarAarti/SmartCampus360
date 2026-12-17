CREATE TABLE attendance_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_code VARCHAR(64) NOT NULL,
    subject_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    classroom_id BIGINT NULL,
    session_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NULL,
    qr_token_hash VARCHAR(128) NULL,
    qr_expires_at DATETIME(6) NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_attendance_sessions PRIMARY KEY (id),
    CONSTRAINT uk_attendance_sessions_code UNIQUE (session_code),
    CONSTRAINT fk_attendance_sessions_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_sessions_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_sessions_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_sessions_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_attendance_sessions_subject_date ON attendance_sessions (subject_id, session_date);
CREATE INDEX idx_attendance_sessions_faculty_date ON attendance_sessions (faculty_id, session_date);
CREATE INDEX idx_attendance_sessions_semester_id ON attendance_sessions (semester_id);

CREATE TABLE attendance_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    marked_at DATETIME(6) NOT NULL,
    source VARCHAR(30) NOT NULL,
    remarks VARCHAR(255) NULL,
    marked_by_user_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_attendance_records PRIMARY KEY (id),
    CONSTRAINT uk_attendance_records_session_student UNIQUE (session_id, student_id),
    CONSTRAINT fk_attendance_records_session FOREIGN KEY (session_id) REFERENCES attendance_sessions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_records_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_records_marked_by FOREIGN KEY (marked_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_attendance_records_student_status ON attendance_records (student_id, status);
