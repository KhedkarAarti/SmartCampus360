CREATE TABLE timetables (
    id BIGINT NOT NULL AUTO_INCREMENT,
    program_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    academic_year_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    version_number INT NOT NULL DEFAULT 1,
    status VARCHAR(30) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    published_at DATETIME(6) NULL,
    created_by_user_id BIGINT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_timetables PRIMARY KEY (id),
    CONSTRAINT uk_timetables_sem_version UNIQUE (semester_id, version_number),
    CONSTRAINT chk_timetables_version CHECK (version_number > 0),
    CONSTRAINT fk_timetables_program FOREIGN KEY (program_id) REFERENCES academic_programs (id) ON DELETE RESTRICT,
    CONSTRAINT fk_timetables_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE RESTRICT,
    CONSTRAINT fk_timetables_year FOREIGN KEY (academic_year_id) REFERENCES academic_years (id) ON DELETE RESTRICT,
    CONSTRAINT fk_timetables_created_by FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_timetables_program_status ON timetables (program_id, status);

CREATE TABLE timetable_entries (
    id BIGINT NOT NULL AUTO_INCREMENT,
    timetable_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    faculty_id BIGINT NOT NULL,
    classroom_id BIGINT NOT NULL,
    day_of_week VARCHAR(15) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_type VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_timetable_entries PRIMARY KEY (id),
    CONSTRAINT uk_tt_entry_classroom_slot UNIQUE (timetable_id, classroom_id, day_of_week, start_time),
    CONSTRAINT uk_tt_entry_faculty_slot UNIQUE (timetable_id, faculty_id, day_of_week, start_time),
    CONSTRAINT chk_timetable_entries_time CHECK (end_time > start_time),
    CONSTRAINT fk_timetable_entries_timetable FOREIGN KEY (timetable_id) REFERENCES timetables (id) ON DELETE CASCADE,
    CONSTRAINT fk_timetable_entries_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE RESTRICT,
    CONSTRAINT fk_timetable_entries_classroom FOREIGN KEY (classroom_id) REFERENCES classrooms (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_tt_entries_faculty_window ON timetable_entries (faculty_id, day_of_week, start_time, end_time);
CREATE INDEX idx_tt_entries_classroom_window ON timetable_entries (classroom_id, day_of_week, start_time, end_time);
CREATE INDEX idx_tt_entries_timetable_day ON timetable_entries (timetable_id, day_of_week, start_time);
