-- Duplicate patients the registrar chose to register anyway; MRD reviews these later
CREATE TABLE patient_duplicate_review (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id uuid NOT NULL REFERENCES patient (id),
    matched_patient_id uuid NOT NULL REFERENCES patient (id),
    score integer NOT NULL,
    reasons varchar(255) NOT NULL,
    override_reason varchar(500) NOT NULL,
    status varchar(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CONFIRMED_DUPLICATE', 'NOT_DUPLICATE')),
    created_by uuid REFERENCES app_user (id),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_dup_review_status ON patient_duplicate_review (status);

-- A repeated request with the same Idempotency-Key returns the first result
CREATE TABLE idempotency_key (
    idem_key varchar(100) NOT NULL,
    username varchar(100) NOT NULL,
    patient_id uuid NOT NULL REFERENCES patient (id),
    created_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (idem_key, username)
);
