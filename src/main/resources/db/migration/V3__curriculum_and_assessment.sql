CREATE TABLE study_tracks (
    id UUID PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    cefr_level VARCHAR(4) NOT NULL,
    description TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE study_track_topics (
    track_id UUID NOT NULL REFERENCES study_tracks (id) ON DELETE CASCADE,
    topic_order INT NOT NULL,
    topic_title VARCHAR(200) NOT NULL,
    PRIMARY KEY (track_id, topic_order)
);

CREATE TABLE materials (
    id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    material_type VARCHAR(32) NOT NULL,
    resource_url VARCHAR(512) NOT NULL,
    cefr_level VARCHAR(4) NOT NULL,
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_materials_level_type ON materials (cefr_level, material_type);

CREATE TABLE material_tags (
    material_id UUID NOT NULL REFERENCES materials (id) ON DELETE CASCADE,
    tag VARCHAR(64) NOT NULL,
    PRIMARY KEY (material_id, tag)
);

CREATE TABLE lesson_assignments (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    lesson_session_id UUID REFERENCES lesson_sessions (id) ON DELETE SET NULL,
    material_id UUID REFERENCES materials (id) ON DELETE SET NULL,
    title VARCHAR(200) NOT NULL,
    instructions TEXT NOT NULL,
    due_at TIMESTAMPTZ,
    status VARCHAR(16) NOT NULL,
    submission_notes TEXT,
    teacher_feedback TEXT,
    submitted_at TIMESTAMPTZ,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_assignments_student_status ON lesson_assignments (student_id, status);

CREATE TABLE skill_assessments (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    lesson_session_id UUID REFERENCES lesson_sessions (id) ON DELETE SET NULL,
    skill VARCHAR(32) NOT NULL,
    score NUMERIC(4, 1) NOT NULL CHECK (score >= 0.0 AND score <= 10.0),
    target_cefr_level VARCHAR(4) NOT NULL,
    rubric_notes TEXT NOT NULL,
    assessed_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_assessments_student_date ON skill_assessments (student_id, assessed_at ASC);
