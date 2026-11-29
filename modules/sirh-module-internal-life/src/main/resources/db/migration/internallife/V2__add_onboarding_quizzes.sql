-- SIRH Module Internal Life — Onboarding Quizzes Schema (sirh_internal_life)
CREATE TABLE onboarding_quizzes (
    id CHAR(36) NOT NULL,
    company_id CHAR(36) NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(2000) NULL,
    passing_score_percent INT NOT NULL DEFAULT 70,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    published_at_utc DATETIME(6) NULL,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_onboarding_quizzes PRIMARY KEY (id),
    INDEX idx_oq_company_pub (company_id, published)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE onboarding_quiz_questions (
    id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    question_type VARCHAR(30) NOT NULL,
    prompt VARCHAR(1000) NOT NULL,
    explanation VARCHAR(2000) NULL,
    display_order INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_onboarding_quiz_questions PRIMARY KEY (id),
    CONSTRAINT fk_oqq_quiz FOREIGN KEY (quiz_id) REFERENCES onboarding_quizzes(id) ON DELETE CASCADE,
    INDEX idx_oqq_quiz_order (quiz_id, display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE onboarding_quiz_choices (
    id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    label VARCHAR(500) NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_onboarding_quiz_choices PRIMARY KEY (id),
    CONSTRAINT fk_oqc_question FOREIGN KEY (question_id) REFERENCES onboarding_quiz_questions(id) ON DELETE CASCADE,
    INDEX idx_oqc_question_order (question_id, display_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE onboarding_quiz_attempts (
    id CHAR(36) NOT NULL,
    quiz_id CHAR(36) NOT NULL,
    employee_id CHAR(36) NOT NULL,
    started_at_utc DATETIME(6) NOT NULL,
    submitted_at_utc DATETIME(6) NULL,
    total_questions INT NOT NULL DEFAULT 0,
    correct_answers INT NULL,
    score_percent DOUBLE NULL,
    passed BOOLEAN NULL,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_onboarding_quiz_attempts PRIMARY KEY (id),
    CONSTRAINT fk_oqa_quiz FOREIGN KEY (quiz_id) REFERENCES onboarding_quizzes(id) ON DELETE CASCADE,
    INDEX idx_oqa_quiz_emp (quiz_id, employee_id),
    INDEX idx_oqa_emp (employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE onboarding_quiz_attempt_answers (
    id CHAR(36) NOT NULL,
    attempt_id CHAR(36) NOT NULL,
    question_id CHAR(36) NOT NULL,
    selected_choice_ids VARCHAR(2000) NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT pk_onboarding_quiz_attempt_answers PRIMARY KEY (id),
    CONSTRAINT fk_oqaa_attempt FOREIGN KEY (attempt_id) REFERENCES onboarding_quiz_attempts(id) ON DELETE CASCADE,
    INDEX idx_oqaa_attempt (attempt_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
