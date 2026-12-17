CREATE TABLE books (
    id BIGINT NOT NULL AUTO_INCREMENT,
    isbn VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    author VARCHAR(150) NOT NULL,
    publisher VARCHAR(150) NULL,
    category VARCHAR(80) NOT NULL,
    publication_year INT NULL,
    edition VARCHAR(40) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_books PRIMARY KEY (id),
    CONSTRAINT uk_books_isbn UNIQUE (isbn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_books_title ON books (title);
CREATE INDEX idx_books_category ON books (category);

CREATE TABLE book_copies (
    id BIGINT NOT NULL AUTO_INCREMENT,
    book_id BIGINT NOT NULL,
    accession_number VARCHAR(50) NOT NULL,
    shelf_location VARCHAR(60) NULL,
    copy_status VARCHAR(30) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_book_copies PRIMARY KEY (id),
    CONSTRAINT uk_book_copies_accession UNIQUE (accession_number),
    CONSTRAINT fk_book_copies_book FOREIGN KEY (book_id) REFERENCES books (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_book_copies_book_status ON book_copies (book_id, copy_status);

CREATE TABLE book_issues (
    id BIGINT NOT NULL AUTO_INCREMENT,
    book_copy_id BIGINT NOT NULL,
    borrower_user_id BIGINT NOT NULL,
    issued_by_user_id BIGINT NULL,
    issue_date DATE NOT NULL,
    due_date DATE NOT NULL,
    return_date DATE NULL,
    issue_status VARCHAR(30) NOT NULL,
    fine_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    fine_paid BOOLEAN NOT NULL DEFAULT FALSE,
    active_copy_lock BIGINT GENERATED ALWAYS AS (
        CASE WHEN issue_status IN ('ISSUED', 'OVERDUE') THEN book_copy_id ELSE NULL END
    ) STORED,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_book_issues PRIMARY KEY (id),
    CONSTRAINT uk_book_issues_active_copy UNIQUE (active_copy_lock),
    CONSTRAINT chk_book_issues_dates CHECK (due_date >= issue_date),
    CONSTRAINT chk_book_issues_fine CHECK (fine_amount >= 0),
    CONSTRAINT fk_book_issues_copy FOREIGN KEY (book_copy_id) REFERENCES book_copies (id) ON DELETE RESTRICT,
    CONSTRAINT fk_book_issues_borrower FOREIGN KEY (borrower_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_book_issues_issued_by FOREIGN KEY (issued_by_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_book_issues_borrower_status ON book_issues (borrower_user_id, issue_status);
CREATE INDEX idx_book_issues_due_date ON book_issues (due_date, issue_status);
