-- Run this ONLY if you already have the medicord database and want to keep your data.
-- (Running the new full schema.sql instead also works, but it resets all data.)
USE medicord;

CREATE TABLE IF NOT EXISTS clinic_days (
    day_date  DATE PRIMARY KEY,
    status    ENUM('Open','Closed') NOT NULL DEFAULT 'Open',
    closed_by VARCHAR(30) NULL,
    closed_at DATETIME NULL,
    CONSTRAINT fk_day_user FOREIGN KEY (closed_by) REFERENCES users(username)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS activity_log (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(30)  NOT NULL,
    action     VARCHAR(255) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_log_user FOREIGN KEY (username) REFERENCES users(username)
) ENGINE=InnoDB;

INSERT INTO activity_log (username, action, created_at) VALUES
('reception', 'Registered patient Juan Dela Cruz',        TIMESTAMP(CURDATE(), '09:42:00')),
('doctor',    'Saved consultation for Maria Lopez',       TIMESTAMP(CURDATE(), '09:15:00')),
('admin',     'Created staff account lgarcia',            TIMESTAMP(CURDATE(), '08:58:00')),
('reception', 'Booked appointment for Pedro Ramos',       TIMESTAMP(CURDATE(), '08:30:00')),
('doctor',    'Updated patient record #1021',             TIMESTAMP(CURDATE(), '08:05:00'));
