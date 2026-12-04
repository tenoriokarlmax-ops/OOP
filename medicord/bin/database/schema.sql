-- LAYER: Database (MySQL) - run this whole file once in MySQL Workbench / phpMyAdmin.
-- Requires MySQL 5.7+ (8.x recommended).
--
-- ===================== NORMALIZATION NOTES (1NF -> 2NF -> 3NF) =====================
-- users
--   1NF: every column is atomic (full_name, username, role ...); no repeating groups.
--   2NF: single-column surrogate PK (id), so no partial dependency is possible.
--   3NF: every non-key column describes the user only. Role is a single value
--        (ENUM) with no attributes of its own, so there is no transitive dependency.
-- patients
--   1NF: contact, address, guardian are single atomic values; one row per patient.
--   2NF: single-column PK (id) - no partial dependency.
--   3NF: nothing is derived from a non-key column (age is computed from birth_date
--        in code, never stored).
-- appointments
--   1NF: one visit per row.
--   2NF: single-column PK (id).
--   3NF: patient name and doctor name are NOT stored here; they are reached through
--        the FKs (patient_id, doctor_username) and fetched with JOINs.
-- consultations
--   1NF: one consultation per row.
--   2NF: single-column PK (id).
--   3NF: same rule as appointments - patient name comes from patients via FK.
-- clinic_days
--   1NF: one row per calendar day. 2NF: single-column PK (day_date).
--   3NF: closed_by is an FK to users; no user details are repeated here.
-- activity_log
--   1NF: one action per row. 2NF: single-column PK (id).
--   3NF: only the username (FK) is stored, never the user's details.
-- ===================================================================================

CREATE DATABASE IF NOT EXISTS medicord CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE medicord;

DROP TABLE IF EXISTS activity_log;
DROP TABLE IF EXISTS clinic_days;
DROP TABLE IF EXISTS consultations;
DROP TABLE IF EXISTS appointments;
DROP TABLE IF EXISTS patients;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL UNIQUE,
    full_name     VARCHAR(100) NOT NULL,
    password_hash CHAR(64)     NOT NULL,                       -- SHA-256 hex
    role          ENUM('Admin','Receptionist','Doctor') NOT NULL,
    status        ENUM('Active','Inactive') NOT NULL DEFAULT 'Active',
    is_archived   TINYINT(1)   NOT NULL DEFAULT 0,             -- soft delete (RULE 6); never hard-deleted
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE patients (
    id              VARCHAR(10)  NOT NULL PRIMARY KEY,         -- 'P-1021' format
    full_name       VARCHAR(100) NOT NULL,
    sex             ENUM('Female','Male') NOT NULL,
    birth_date      DATE         NOT NULL,
    contact_number  VARCHAR(15)  NOT NULL,
    address         VARCHAR(255) NOT NULL DEFAULT '',
    guardian        VARCHAR(100) NOT NULL DEFAULT '',
    registered_date DATE         NOT NULL
) ENGINE=InnoDB;

CREATE TABLE appointments (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    patient_id      VARCHAR(10)  NOT NULL,
    doctor_username VARCHAR(30)  NOT NULL,
    appt_date       DATE         NOT NULL,
    appt_time       TIME         NOT NULL,
    reason          VARCHAR(150) NOT NULL,
    status          ENUM('Waiting','In consultation','Done') NOT NULL DEFAULT 'Waiting',
    CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id)      REFERENCES patients(id),
    CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_username) REFERENCES users(username)
) ENGINE=InnoDB;

CREATE TABLE consultations (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    patient_id      VARCHAR(10)  NOT NULL,
    doctor_username VARCHAR(30)  NOT NULL,
    consult_date    DATE         NOT NULL,
    diagnosis       TEXT         NOT NULL,
    prescription    VARCHAR(255) NOT NULL DEFAULT 'None',
    CONSTRAINT fk_cons_patient FOREIGN KEY (patient_id)      REFERENCES patients(id),
    CONSTRAINT fk_cons_doctor  FOREIGN KEY (doctor_username) REFERENCES users(username)
) ENGINE=InnoDB;

-- End-of-day close: a day with no row (or status 'Open') is open. Closing keeps every record.
CREATE TABLE clinic_days (
    day_date  DATE PRIMARY KEY,
    status    ENUM('Open','Closed') NOT NULL DEFAULT 'Open',
    closed_by VARCHAR(30) NULL,
    closed_at DATETIME NULL,
    CONSTRAINT fk_day_user FOREIGN KEY (closed_by) REFERENCES users(username)
) ENGINE=InnoDB;

-- Admin Overview "Recent activity"
CREATE TABLE activity_log (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(30)  NOT NULL,
    action     VARCHAR(255) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_log_user FOREIGN KEY (username) REFERENCES users(username)
) ENGINE=InnoDB;

-- ============================ SEED DATA (matches the old dummy data) ============================
-- Passwords are SHA-256 hashes: admin123, reception123, doctor123.
-- lgarcia and mvillanue use the default password for new accounts: medicord123
INSERT INTO users (username, full_name, password_hash, role, status, is_archived) VALUES
('admin',     'Maria Santos',    '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'Admin',        'Active',   0),
('reception', 'Ana Reyes',       '5145dba3b6bda2d610d2c5c435a1c2481eefd3146b6a7e004ad73f794386e031', 'Receptionist', 'Active',   0),
('doctor',    'Dr. Jose Cruz',   'f348d5628621f3d8f59c8cabda0f8eb0aa7e0514a90be7571020b1336f26c113', 'Doctor',       'Active',   0),
('lgarcia',   'Dr. Liza Garcia', 'fbaf40fe53fde9dab47a7d1612221cc0287ce300384638edf691465486a7a37b', 'Doctor',       'Active',   0),
('mvillanue', 'Mark Villanueva', 'fbaf40fe53fde9dab47a7d1612221cc0287ce300384638edf691465486a7a37b', 'Receptionist', 'Inactive', 0);

-- Birth dates are placeholders (the old dummy data had none).
-- P-1025 Elena Torres exists because the old Doctor queue listed her.
INSERT INTO patients (id, full_name, sex, birth_date, contact_number, address, guardian, registered_date) VALUES
('P-1021', 'Maria Lopez',      'Female', '1995-03-14', '0917 123 4567', '', '', '2026-11-20'),
('P-1022', 'Pedro Ramos',      'Male',   '1971-08-02', '0918 222 3344', '', '', '2026-11-21'),
('P-1023', 'Juan Dela Cruz',   'Male',   '1988-12-25', '0920 555 7788', '', '', '2026-11-24'),
('P-1024', 'Carmen Bautista',  'Female', '2021-05-09', '0915 888 1122', '', '', '2026-11-25'),
('P-1025', 'Elena Torres',     'Female', '1980-01-30', '0917 000 1025', '', '', '2026-11-26');

-- Appointments use CURDATE() so "today's schedule" is populated the day you run this script.
-- Before a later demo, refresh with:  UPDATE appointments SET appt_date = CURDATE();
INSERT INTO appointments (patient_id, doctor_username, appt_date, appt_time, reason, status) VALUES
('P-1021', 'doctor',  CURDATE(), '09:00:00', 'Prenatal check-up', 'Done'),
('P-1022', 'lgarcia', CURDATE(), '09:30:00', 'Blood pressure',    'In consultation'),
('P-1023', 'doctor',  CURDATE(), '10:00:00', 'Fever and cough',   'Waiting'),
('P-1024', 'lgarcia', CURDATE(), '10:30:00', 'Immunization',      'Waiting'),
('P-1025', 'doctor',  CURDATE(), '11:00:00', 'Follow-up',         'Waiting');

INSERT INTO consultations (patient_id, doctor_username, consult_date, diagnosis, prescription) VALUES
('P-1021', 'doctor', '2026-11-20', 'Normal pregnancy, 28 weeks', 'Prenatal vitamins'),
('P-1022', 'doctor', '2026-11-21', 'Hypertension, stage 1',      'Amlodipine 5 mg daily'),
('P-1024', 'doctor', '2026-11-24', 'Routine immunization',       'None');

INSERT INTO activity_log (username, action, created_at) VALUES
('reception', 'Registered patient Juan Dela Cruz',        TIMESTAMP(CURDATE(), '09:42:00')),
('doctor',    'Saved consultation for Maria Lopez',       TIMESTAMP(CURDATE(), '09:15:00')),
('admin',     'Created staff account lgarcia',            TIMESTAMP(CURDATE(), '08:58:00')),
('reception', 'Booked appointment for Pedro Ramos',       TIMESTAMP(CURDATE(), '08:30:00')),
('doctor',    'Updated patient record #1021',             TIMESTAMP(CURDATE(), '08:05:00'));
