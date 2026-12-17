CREATE TABLE examinations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    exam_code VARCHAR(40) NOT NULL,
    exam_type VARCHAR(30) NOT NULL,
    academic_year_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_examinations PRIMARY KEY (id),
    CONSTRAINT uk_examinations_code UNIQUE (exam_code),
    CONSTRAINT chk_examinations_dates CHECK (end_date >= start_date),
    CONSTRAINT fk_examinations_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT,
    CONSTRAINT fk_examinations_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_examinations_semester_status ON examinations (semester_id, status);

CREATE TABLE exam_schedules (
    id BIGINT NOT NULL AUTO_INCREMENT,
    examination_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    classroom_id BIGINT NULL,
    exam_date DATE NOT NULL,
    start_time TIME NOT NULL,
    duration_minutes INT NOT NULL,
    max_marks DECIMAL(6,2) NOT NULL,
    passing_marks DECIMAL(6,2) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_exam_schedules PRIMARY KEY (id),
    CONSTRAINT uk_exam_schedules_exam_subject UNIQUE (examination_id, subject_id),
    CONSTRAINT chk_exam_schedules_marks CHECK (duration_minutes > 0 AND max_marks > 0 AND passing_marks >= 0 AND passing_marks <= max_marks),
    CONSTRAINT fk_exam_schedules_examination FOREIGN KEY (examination_id) REFERENCES examinations (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_schedules_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_schedules_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_exam_schedules_date ON exam_schedules (exam_date);

CREATE TABLE exam_registrations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    examination_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    seat_number VARCHAR(40) NULL,
    status VARCHAR(30) NOT NULL,
    registered_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_exam_registrations PRIMARY KEY (id),
    CONSTRAINT uk_exam_registrations_exam_student UNIQUE (examination_id, student_id),
    CONSTRAINT fk_exam_registrations_examination FOREIGN KEY (examination_id) REFERENCES examinations (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_registrations_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_exam_registrations_student_id ON exam_registrations (student_id);

CREATE TABLE exam_results (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_schedule_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    marks_obtained DECIMAL(6,2) NOT NULL,
    grade VARCHAR(10) NULL,
    result_status VARCHAR(30) NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    published_at DATETIME(6) NULL,
    evaluated_by_user_id BIGINT NULL,
    remarks VARCHAR(255) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_exam_results PRIMARY KEY (id),
    CONSTRAINT uk_exam_results_schedule_student UNIQUE (exam_schedule_id, student_id),
    CONSTRAINT chk_exam_results_marks CHECK (marks_obtained >= 0),
    CONSTRAINT fk_exam_results_schedule FOREIGN KEY (exam_schedule_id) REFERENCES exam_schedules (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_results_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_exam_results_evaluated_by FOREIGN KEY (evaluated_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_exam_results_student_published ON exam_results (student_id, published);
