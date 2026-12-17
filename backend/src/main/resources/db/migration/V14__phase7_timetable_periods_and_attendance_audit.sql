CREATE TABLE timetable_periods (
    id BIGINT NOT NULL AUTO_INCREMENT,
    timetable_id BIGINT NOT NULL,
    day_of_week VARCHAR(15) NOT NULL,
    period_number INT NOT NULL,
    label VARCHAR(60) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    slot_type VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_timetable_periods PRIMARY KEY (id),
    CONSTRAINT uk_timetable_periods_number UNIQUE (timetable_id, day_of_week, period_number),
    CONSTRAINT chk_timetable_periods_number CHECK (period_number > 0),
    CONSTRAINT chk_timetable_periods_time CHECK (end_time > start_time),
    CONSTRAINT fk_timetable_periods_timetable FOREIGN KEY (timetable_id)
        REFERENCES timetables (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_timetable_periods_timetable_day_time
    ON timetable_periods (timetable_id, day_of_week, start_time, end_time);

CREATE TABLE attendance_record_audit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attendance_record_id BIGINT NOT NULL,
    previous_status VARCHAR(30) NOT NULL,
    new_status VARCHAR(30) NOT NULL,
    changed_by_user_id BIGINT NULL,
    changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reason VARCHAR(255) NULL,
    CONSTRAINT pk_attendance_record_audit PRIMARY KEY (id),
    CONSTRAINT fk_attendance_record_audit_record FOREIGN KEY (attendance_record_id)
        REFERENCES attendance_records (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_record_audit_user FOREIGN KEY (changed_by_user_id)
        REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_attendance_record_audit_record_time
    ON attendance_record_audit (attendance_record_id, changed_at);
