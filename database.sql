-- ============================================
-- Hospital Queue Management System - Database
-- Run this in MySQL before starting the app
-- ============================================

CREATE DATABASE IF NOT EXISTS hospital_qms;
USE hospital_qms;

-- Departments / Service counters
CREATE TABLE IF NOT EXISTS departments (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    code        VARCHAR(10)  NOT NULL UNIQUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Queue tickets
CREATE TABLE IF NOT EXISTS queue_tickets (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    ticket_number   VARCHAR(20) NOT NULL UNIQUE,
    patient_name    VARCHAR(150) NOT NULL,
    patient_phone   VARCHAR(20),
    department_id   INT NOT NULL,
    priority        ENUM('NORMAL','URGENT','EMERGENCY') DEFAULT 'NORMAL',
    status          ENUM('WAITING','SERVING','SERVED','SKIPPED') DEFAULT 'WAITING',
    issued_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    served_at       TIMESTAMP NULL,
    counter_number  INT DEFAULT NULL,
    FOREIGN KEY (department_id) REFERENCES departments(id)
);

-- Seed departments
INSERT IGNORE INTO departments (name, code) VALUES
('General Consultation', 'GEN'),
('Pharmacy',             'PHM'),
('Laboratory',           'LAB'),
('Radiology',            'RAD'),
('Emergency',            'EMG'),
('Dental',               'DEN');
