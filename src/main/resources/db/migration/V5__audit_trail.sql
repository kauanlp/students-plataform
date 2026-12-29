CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(128) NOT NULL,
    actor VARCHAR(120) NOT NULL,
    reason TEXT NOT NULL,
    metadata_json TEXT NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_audit_logs_action_time ON audit_logs (action, occurred_at DESC);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_id, occurred_at DESC);
