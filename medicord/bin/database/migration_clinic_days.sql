-- Run this ONLY if you already ran the older schema.sql and want to keep your data.
-- (Re-running the new schema.sql instead also works, but it resets all data.)
USE medicord;

CREATE TABLE IF NOT EXISTS clinic_days (
    day_date  DATE PRIMARY KEY,
    status    ENUM('Open','Closed') NOT NULL DEFAULT 'Open',
    closed_by VARCHAR(30) NULL,
    closed_at DATETIME NULL,
    CONSTRAINT fk_day_user FOREIGN KEY (closed_by) REFERENCES users(username)
) ENGINE=InnoDB;
