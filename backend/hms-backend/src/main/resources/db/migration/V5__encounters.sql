CREATE SEQUENCE visit_seq START 1;

-- One row per visit (episode). The MRN is the person, the visit number is the episode.
CREATE TABLE encounter (
    id                  uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id          uuid        NOT NULL REFERENCES patient (id),
    visit_number        varchar(20) NOT NULL UNIQUE,
    encounter_class     varchar(10) NOT NULL
        CHECK (encounter_class IN ('OP', 'IP', 'ER', 'DAYCARE', 'TELE')),
    status              varchar(30) NOT NULL
        CHECK (status IN ('ARRIVED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'ADMITTED',
                          'DISCHARGE_INITIATED', 'DISCHARGED', 'CLOSED',
                          'LAMA', 'DAMA', 'ABSCONDED', 'EXPIRED', 'TRANSFERRED_OUT')),
    department          varchar(100) NOT NULL,
    payer_type          varchar(20) NOT NULL DEFAULT 'SELF'
        CHECK (payer_type IN ('SELF', 'INSURANCE', 'CORPORATE', 'SCHEME')),
    start_datetime      timestamptz NOT NULL DEFAULT now(),
    end_datetime        timestamptz,
    parent_encounter_id uuid REFERENCES encounter (id),
    created_by          uuid REFERENCES app_user (id),
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    version             bigint      NOT NULL DEFAULT 0
);

CREATE INDEX idx_encounter_patient ON encounter (patient_id, start_datetime DESC);

-- Rule FR-EN-2: a patient can have at most one open inpatient stay, enforced by the database itself
CREATE UNIQUE INDEX uq_one_open_ip_per_patient ON encounter (patient_id)
    WHERE encounter_class = 'IP' AND status IN ('ADMITTED', 'DISCHARGE_INITIATED');

-- Rule FR-EN-5: every status change is written here and never changed afterwards
CREATE TABLE encounter_status_history (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    encounter_id uuid        NOT NULL REFERENCES encounter (id),
    from_status  varchar(30),
    to_status    varchar(30) NOT NULL,
    changed_by   uuid REFERENCES app_user (id),
    changed_at   timestamptz NOT NULL DEFAULT now(),
    reason       varchar(500)
);

CREATE INDEX idx_enc_history_encounter ON encounter_status_history (encounter_id, changed_at);

INSERT INTO permission (id, code, description)
SELECT gen_random_uuid(), v.code, v.description
FROM (VALUES
    ('ENCOUNTER_CREATE', 'Start an OP or ER visit'),
    ('ENCOUNTER_READ', 'View visits and their status history'),
    ('ENCOUNTER_UPDATE', 'Move an OP or ER visit through its statuses'),
    ('ENCOUNTER_ADMIT', 'Admit a patient and manage the inpatient stay')
) AS v(code, description)
WHERE NOT EXISTS (SELECT 1 FROM permission p WHERE p.code = v.code);

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
    ('REGISTRAR', 'ENCOUNTER_CREATE'),
    ('NURSE',     'ENCOUNTER_CREATE'),
    ('REGISTRAR', 'ENCOUNTER_READ'),
    ('NURSE',     'ENCOUNTER_READ'),
    ('DOCTOR',    'ENCOUNTER_READ'),
    ('MRD',       'ENCOUNTER_READ'),
    ('REGISTRAR', 'ENCOUNTER_UPDATE'),
    ('NURSE',     'ENCOUNTER_UPDATE'),
    ('DOCTOR',    'ENCOUNTER_UPDATE'),
    ('DOCTOR',    'ENCOUNTER_ADMIT')
) AS m(role_name, perm_code)
JOIN app_role r   ON r.name = m.role_name
JOIN permission p ON p.code = m.perm_code
WHERE NOT EXISTS (
    SELECT 1 FROM role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
);
