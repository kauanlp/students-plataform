CREATE TABLE students (
    id UUID PRIMARY KEY,
    full_name VARCHAR(160) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(40),
    cefr_level VARCHAR(4) NOT NULL,
    learning_goal VARCHAR(32) NOT NULL,
    timezone VARCHAR(64) NOT NULL,
    preferred_channel VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_students_status ON students (status);

CREATE TABLE student_notes (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    author VARCHAR(120) NOT NULL,
    content TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_student_notes_student ON student_notes (student_id, created_at DESC);

CREATE TABLE enrollment_contracts (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE RESTRICT,
    contract_type VARCHAR(32) NOT NULL,
    total_credits INT NOT NULL CHECK (total_credits >= 0),
    remaining_credits INT NOT NULL CHECK (remaining_credits >= 0),
    price_minor_units BIGINT NOT NULL CHECK (price_minor_units >= 0),
    currency VARCHAR(3) NOT NULL,
    billing_day_of_month INT CHECK (billing_day_of_month IS NULL OR billing_day_of_month BETWEEN 1 AND 28),
    valid_from TIMESTAMPTZ NOT NULL,
    valid_until TIMESTAMPTZ,
    status VARCHAR(16) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_contracts_student_status ON enrollment_contracts (student_id, status);

CREATE TABLE class_groups (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    cefr_level VARCHAR(4) NOT NULL,
    channel VARCHAR(32) NOT NULL,
    max_students INT NOT NULL CHECK (max_students BETWEEN 2 AND 10),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE class_group_members (
    group_id UUID NOT NULL REFERENCES class_groups (id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    PRIMARY KEY (group_id, student_id)
);
