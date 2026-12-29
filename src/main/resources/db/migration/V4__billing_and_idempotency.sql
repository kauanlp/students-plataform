CREATE TABLE invoices (
    id UUID PRIMARY KEY,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE RESTRICT,
    contract_id UUID REFERENCES enrollment_contracts (id) ON DELETE SET NULL,
    description VARCHAR(255) NOT NULL,
    amount_minor_units BIGINT NOT NULL CHECK (amount_minor_units >= 0),
    currency VARCHAR(3) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(16) NOT NULL,
    payment_proof_url VARCHAR(512),
    notes TEXT,
    paid_at TIMESTAMPTZ,
    idempotency_key VARCHAR(128) UNIQUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_invoices_student_due ON invoices (student_id, due_date DESC);
CREATE INDEX idx_invoices_due_date ON invoices (due_date);

CREATE TABLE credit_ledger_entries (
    id UUID PRIMARY KEY,
    contract_id UUID NOT NULL REFERENCES enrollment_contracts (id) ON DELETE CASCADE,
    student_id UUID NOT NULL REFERENCES students (id) ON DELETE CASCADE,
    delta INT NOT NULL,
    balance_after INT NOT NULL CHECK (balance_after >= 0),
    reason VARCHAR(255) NOT NULL,
    reference_id VARCHAR(128),
    actor VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_credit_ledger_student ON credit_ledger_entries (student_id, created_at DESC);
CREATE INDEX idx_credit_ledger_contract ON credit_ledger_entries (contract_id, created_at DESC);

CREATE TABLE idempotency_records (
    idempotency_key VARCHAR(128) PRIMARY KEY,
    operation_type VARCHAR(64) NOT NULL,
    resource_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
