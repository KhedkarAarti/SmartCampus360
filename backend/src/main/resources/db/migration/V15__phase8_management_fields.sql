ALTER TABLE examinations
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE AFTER status;

ALTER TABLE books
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE AFTER edition;

ALTER TABLE students
    ADD COLUMN student_category VARCHAR(40) NOT NULL DEFAULT 'ALL' AFTER academic_status;

ALTER TABLE fee_structures
    ADD COLUMN applicable_student_category VARCHAR(40) NOT NULL DEFAULT 'ALL' AFTER fee_category;
