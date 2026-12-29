CREATE TABLE lesson_sessions (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE RESTRICT,
    class_group_id UUID REFERENCES class_groups (id) ON DELETE SET NULL,
    contract_id UUID REFERENCES enrollment_contracts (id) ON DELETE SET NULL,
    scheduled_start TIMESTAMPTZ NOT NULL,
    scheduled_end TIMESTAMPTZ NOT NULL,
    channel VARCHAR(32) NOT NULL,
    meeting_url VARCHAR(512),
    status VARCHAR(32) NOT NULL,
    attendance_status VARCHAR(16) NOT NULL,
    post_lesson_summary TEXT,
    recurrence_series_id UUID,
    credit_consumed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CHECK (scheduled_end > scheduled_start)
);

CREATE INDEX idx_lessons_student_start ON lesson_sessions (student_id, scheduled_start DESC);
CREATE INDEX idx_lessons_active_window ON lesson_sessions (status, scheduled_start, scheduled_end);
