CREATE TABLE model_metadata (
    id BIGINT NOT NULL AUTO_INCREMENT,
    model_name VARCHAR(100) NOT NULL,
    model_version VARCHAR(40) NOT NULL,
    algorithm VARCHAR(50) NOT NULL,
    target_domain VARCHAR(60) NOT NULL,
    metrics_json TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    trained_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_model_metadata PRIMARY KEY (id),
    CONSTRAINT uk_model_metadata_name_version UNIQUE (model_name, model_version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE prediction_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    model_metadata_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    semester_id BIGINT NULL,
    prediction_type VARCHAR(40) NOT NULL,
    predicted_label VARCHAR(60) NOT NULL,
    predicted_score DECIMAL(6,2) NULL,
    confidence DECIMAL(5,4) NULL,
    feature_contributions_json TEXT NULL,
    input_snapshot_ref VARCHAR(120) NULL,
    generated_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_prediction_records PRIMARY KEY (id),
    CONSTRAINT fk_prediction_records_model FOREIGN KEY (model_metadata_id) REFERENCES model_metadata (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prediction_records_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_prediction_records_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_prediction_records_student_type ON prediction_records (student_id, prediction_type, generated_at);

CREATE TABLE student_risk_assessments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    semester_id BIGINT NOT NULL,
    prediction_record_id BIGINT NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    attendance_risk_flag BOOLEAN NOT NULL DEFAULT FALSE,
    academic_risk_flag BOOLEAN NOT NULL DEFAULT FALSE,
    cluster_label VARCHAR(60) NULL,
    explanation_summary TEXT NULL,
    assessed_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_student_risk_assessments PRIMARY KEY (id),
    CONSTRAINT fk_risk_assessments_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_risk_assessments_semester FOREIGN KEY (semester_id) REFERENCES semesters (id) ON DELETE RESTRICT,
    CONSTRAINT fk_risk_assessments_prediction FOREIGN KEY (prediction_record_id) REFERENCES prediction_records (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_risk_assessments_student_sem ON student_risk_assessments (student_id, semester_id);
CREATE INDEX idx_risk_assessments_level ON student_risk_assessments (risk_level);

CREATE TABLE knowledge_documents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    document_id BIGINT NOT NULL,
    processing_status VARCHAR(30) NOT NULL,
    chunk_count INT NOT NULL DEFAULT 0,
    vector_collection VARCHAR(100) NULL,
    last_indexed_at DATETIME(6) NULL,
    error_message VARCHAR(500) NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_knowledge_documents PRIMARY KEY (id),
    CONSTRAINT uk_knowledge_documents_document UNIQUE (document_id),
    CONSTRAINT fk_knowledge_documents_document FOREIGN KEY (document_id) REFERENCES documents (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_knowledge_documents_status ON knowledge_documents (processing_status);

CREATE TABLE knowledge_chunks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    knowledge_document_id BIGINT NOT NULL,
    chunk_index INT NOT NULL,
    content_text TEXT NOT NULL,
    page_number INT NULL,
    section_title VARCHAR(200) NULL,
    external_vector_id VARCHAR(128) NULL,
    token_count INT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_knowledge_chunks PRIMARY KEY (id),
    CONSTRAINT uk_knowledge_chunks_doc_idx UNIQUE (knowledge_document_id, chunk_index),
    CONSTRAINT fk_knowledge_chunks_doc FOREIGN KEY (knowledge_document_id) REFERENCES knowledge_documents (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_knowledge_chunks_vector_id ON knowledge_chunks (external_vector_id);

CREATE TABLE assistant_conversations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(180) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_assistant_conversations PRIMARY KEY (id),
    CONSTRAINT fk_assistant_conversations_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assistant_conversations_user ON assistant_conversations (user_id, updated_at);

CREATE TABLE assistant_messages (
    id BIGINT NOT NULL AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    sender_role VARCHAR(20) NOT NULL,
    message_text TEXT NOT NULL,
    model_used VARCHAR(80) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_assistant_messages PRIMARY KEY (id),
    CONSTRAINT fk_assistant_messages_conversation FOREIGN KEY (conversation_id) REFERENCES assistant_conversations (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_assistant_messages_conversation ON assistant_messages (conversation_id, created_at);

CREATE TABLE retrieval_sources (
    id BIGINT NOT NULL AUTO_INCREMENT,
    assistant_message_id BIGINT NOT NULL,
    knowledge_chunk_id BIGINT NOT NULL,
    relevance_score DECIMAL(5,4) NULL,
    citation_order INT NOT NULL DEFAULT 1,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_retrieval_sources PRIMARY KEY (id),
    CONSTRAINT uk_retrieval_sources_msg_chunk UNIQUE (assistant_message_id, knowledge_chunk_id),
    CONSTRAINT fk_retrieval_sources_message FOREIGN KEY (assistant_message_id) REFERENCES assistant_messages (id) ON DELETE CASCADE,
    CONSTRAINT fk_retrieval_sources_chunk FOREIGN KEY (knowledge_chunk_id) REFERENCES knowledge_chunks (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
