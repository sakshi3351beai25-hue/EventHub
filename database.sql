-- =====================================================================
-- Event Registration and Check-in Hub  -  MySQL schema + sample data
-- Run in MySQL Workbench or:  mysql -u root -p < database.sql
-- WARNING: re-running this script deletes the existing tables and data.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS event_registration_db;
USE event_registration_db;

-- Drop child table first because of foreign keys
DROP TABLE IF EXISTS registrations;
DROP TABLE IF EXISTS participants;
DROP TABLE IF EXISTS events;

-- ---------------------------------------------------------------------
-- events: one row per event. event_id looks like EVT1001.
-- ---------------------------------------------------------------------
CREATE TABLE events (
    event_id              VARCHAR(10)  PRIMARY KEY,
    name                  VARCHAR(100) NOT NULL,
    event_datetime        DATETIME     NOT NULL,
    venue                 VARCHAR(100) NOT NULL,
    registration_deadline DATETIME     NOT NULL,
    capacity              INT          NOT NULL,
    CONSTRAINT chk_capacity CHECK (capacity > 0),
    CONSTRAINT chk_deadline CHECK (registration_deadline <= event_datetime)
);

-- ---------------------------------------------------------------------
-- participants: one row per person. Email is unique.
-- ---------------------------------------------------------------------
CREATE TABLE participants (
    participant_id INT AUTO_INCREMENT PRIMARY KEY,
    name           VARCHAR(100) NOT NULL,
    email          VARCHAR(120) NOT NULL UNIQUE,
    phone          VARCHAR(15)  NOT NULL
);

-- ---------------------------------------------------------------------
-- registrations: links a participant to an event.
-- reg_ref looks like REG1001. A person can register once per event.
-- Cancelling a registration deletes its row.
-- ---------------------------------------------------------------------
CREATE TABLE registrations (
    registration_id INT AUTO_INCREMENT PRIMARY KEY,
    reg_ref         VARCHAR(12) NOT NULL UNIQUE,
    event_id        VARCHAR(10) NOT NULL,
    participant_id  INT         NOT NULL,
    status          ENUM('REGISTERED', 'WAITING', 'CHECKED_IN', 'CHECKED_OUT') NOT NULL DEFAULT 'REGISTERED',
    registered_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    check_in_time   DATETIME    NULL,
    check_out_time  DATETIME    NULL,
    CONSTRAINT fk_reg_event FOREIGN KEY (event_id)
        REFERENCES events(event_id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_participant FOREIGN KEY (participant_id)
        REFERENCES participants(participant_id) ON DELETE CASCADE,
    CONSTRAINT uq_event_participant UNIQUE (event_id, participant_id)
);

-- =====================================================================
-- Sample data (optional)
-- =====================================================================
INSERT INTO events (event_id, name, event_datetime, venue, registration_deadline, capacity) VALUES
('EVT1001', 'Tech Symposium 2027',      '2027-01-15 10:00:00', 'Main Auditorium',    '2027-01-10 23:59:00', 100),
('EVT1002', 'AI & ML Workshop',         '2026-12-20 14:00:00', 'Computer Lab 3',     '2026-12-15 18:00:00', 3),
('EVT1003', 'Annual Cultural Fest',     '2026-11-20 17:00:00', 'Open Air Theatre',   '2026-11-18 23:59:00', 200),
('EVT1004', 'Inter-College Hackathon',  '2027-02-06 09:00:00', 'Innovation Centre',  '2027-01-31 23:59:00', 60);

INSERT INTO participants (participant_id, name, email, phone) VALUES
(1, 'Aarav Sharma',  'aarav.sharma@example.com',  '9876543210'),
(2, 'Diya Patel',    'diya.patel@example.com',    '9876543211'),
(3, 'Rohan Mehta',   'rohan.mehta@example.com',   '9876543212'),
(4, 'Ananya Iyer',   'ananya.iyer@example.com',   '9876543213'),
(5, 'Kabir Singh',   'kabir.singh@example.com',   '9876543214'),
(6, 'Meera Nair',    'meera.nair@example.com',    '9876543215'),
(7, 'Vihaan Gupta',  'vihaan.gupta@example.com',  '9876543216'),
(8, 'Isha Reddy',    'isha.reddy@example.com',    '9876543217');

INSERT INTO registrations (registration_id, reg_ref, event_id, participant_id, status, registered_at, check_in_time, check_out_time) VALUES
-- Tech Symposium: confirmed, ready for check-in
(1,  'REG1001', 'EVT1001', 1, 'REGISTERED',  '2026-11-01 09:15:00', NULL, NULL),
(2,  'REG1002', 'EVT1001', 2, 'REGISTERED',  '2026-11-02 11:40:00', NULL, NULL),
(3,  'REG1003', 'EVT1001', 3, 'REGISTERED',  '2026-11-03 16:05:00', NULL, NULL),
-- AI & ML Workshop: capacity 3 is full, two people are waiting
(4,  'REG1004', 'EVT1002', 4, 'REGISTERED',  '2026-11-05 10:00:00', NULL, NULL),
(5,  'REG1005', 'EVT1002', 5, 'REGISTERED',  '2026-11-05 10:20:00', NULL, NULL),
(6,  'REG1006', 'EVT1002', 6, 'REGISTERED',  '2026-11-06 12:30:00', NULL, NULL),
(7,  'REG1007', 'EVT1002', 7, 'WAITING',     '2026-11-07 08:45:00', NULL, NULL),
(8,  'REG1008', 'EVT1002', 8, 'WAITING',     '2026-11-08 19:10:00', NULL, NULL),
-- Cultural Fest: already happened, shows attendance in reports
(9,  'REG1009', 'EVT1003', 1, 'CHECKED_OUT', '2026-11-10 13:00:00', '2026-11-20 16:50:00', '2026-11-20 21:30:00'),
(10, 'REG1010', 'EVT1003', 2, 'CHECKED_IN',  '2026-11-11 15:25:00', '2026-11-20 17:05:00', NULL),
(11, 'REG1011', 'EVT1003', 4, 'REGISTERED',  '2026-11-12 09:30:00', NULL, NULL),
(12, 'REG1012', 'EVT1003', 6, 'CHECKED_OUT', '2026-11-14 18:00:00', '2026-11-20 17:20:00', '2026-11-20 22:00:00'),
-- Hackathon
(13, 'REG1013', 'EVT1004', 3, 'REGISTERED',  '2026-11-20 10:10:00', NULL, NULL);
