CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    name VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL,
    FOREIGN KEY (role_id) REFERENCES roles(id),
    active BOOLEAN NOT NULL,
    demo_read_only BOOLEAN NOT NULL
);

CREATE TABLE patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    account_id BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (account_id) REFERENCES users(id)
);

CREATE TABLE departments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    name VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE doctors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    account_id BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (account_id) REFERENCES users(id),
    department_id BIGINT NOT NULL,
    FOREIGN KEY (department_id) REFERENCES departments(id),
    specialization VARCHAR(255) NOT NULL
);

CREATE TABLE availability_slots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    doctor_id BIGINT NOT NULL,
    FOREIGN KEY (doctor_id) REFERENCES doctors(id),
    starts_at TIMESTAMP(6) NOT NULL,
    active BOOLEAN NOT NULL,
    UNIQUE (doctor_id, starts_at)
);

CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    patient_id BIGINT NOT NULL,
    FOREIGN KEY (patient_id) REFERENCES patients(id),
    slot_id BIGINT NOT NULL,
    FOREIGN KEY (slot_id) REFERENCES availability_slots(id),
    reserved_slot_id BIGINT UNIQUE,
    FOREIGN KEY (reserved_slot_id) REFERENCES availability_slots(id),
    status VARCHAR(32) NOT NULL
);

CREATE INDEX ix_appointments_patient_status ON appointments(patient_id, status);
CREATE INDEX ix_appointments_slot ON appointments(slot_id);
INSERT INTO roles (name, created_at, updated_at) VALUES
    ('ADMIN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('DOCTOR', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('PATIENT', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

