-- Stage 2a: patient table, MRN sequence, patient permissions

CREATE SEQUENCE mrn_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE patient (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    mrn varchar(12)  NOT NULL UNIQUE,
    given_name varchar(100),
    family_name varchar(100),
    full_name_raw varchar(200),
    name_phonetic varchar(200),
    date_of_birth date,
    dob_estimated boolean NOT NULL DEFAULT false,
    gender varchar(10)  NOT NULL DEFAULT 'UNKNOWN' CHECK (gender IN ('MALE', 'FEMALE', 'OTHER', 'UNKNOWN')),
    blood_group varchar(10),
    primary_phone varchar(20),
    phone_declined boolean NOT NULL DEFAULT false,
    email varchar(255),
    address_line varchar(255),
    city varchar(100),
    state varchar(100),
    pin_code varchar(10),
    identity_status varchar(20) NOT NULL DEFAULT 'VERIFIED' CHECK (identity_status IN ('VERIFIED', 'PROVISIONAL')),
    registration_datetime timestamptz NOT NULL DEFAULT now(),
    registered_by uuid REFERENCES app_user (id),
    is_active boolean NOT NULL DEFAULT true,
    merged_into_patient_id uuid REFERENCES patient (id),
    deceased_datetime timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_patient_phone ON patient (primary_phone);
CREATE INDEX idx_patient_phonetic ON patient (name_phonetic);
CREATE INDEX idx_patient_dob ON patient (date_of_birth);

-- New permissions
INSERT INTO permission (id, code, description)
SELECT gen_random_uuid(), v.code, v.description
FROM (VALUES
    ('PATIENT_SEARCH', 'Search patients'),
    ('PATIENT_READ', 'Open a patient record'),
    ('PATIENT_EDIT_DEMOGRAPHICS', 'Edit phone, address and other demographics'),
    ('PATIENT_EDIT_IDENTITY', 'Edit name, date of birth and gender')
) AS v(code, description)
WHERE NOT EXISTS (SELECT 1 FROM permission p WHERE p.code = v.code);

-- Which role gets which permission (from the Module 1 permission matrix)
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
    ('REGISTRAR', 'PATIENT_SEARCH'),
    ('DOCTOR', 'PATIENT_SEARCH'),
    ('NURSE', 'PATIENT_SEARCH'),
    ('MRD', 'PATIENT_SEARCH'),
    ('REGISTRAR', 'PATIENT_READ'),
    ('DOCTOR', 'PATIENT_READ'),
    ('NURSE', 'PATIENT_READ'),
    ('MRD', 'PATIENT_READ'),
    ('REGISTRAR', 'PATIENT_CREATE'),
    ('MRD', 'PATIENT_CREATE'),
    ('REGISTRAR', 'PATIENT_EDIT_DEMOGRAPHICS'),
    ('MRD', 'PATIENT_EDIT_DEMOGRAPHICS'),
    ('MRD', 'PATIENT_EDIT_IDENTITY')
) AS m(role_name, perm_code)
JOIN app_role r ON r.name = m.role_name
JOIN permission p ON p.code = m.perm_code
WHERE NOT EXISTS (
    SELECT 1 FROM role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
);
