CREATE DATABASE IF NOT EXISTS authentifpcar;
USE authentifpcar;

/* ---------- USUARIOS ---------- */
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'INDIVIDUAL', 'TECHNICIAN') NOT NULL,
    account_status ENUM('ACTIVE', 'PENDING', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

/*
Solicitud de alta de técnico. La cuenta queda PENDING hasta que un ADMIN la revisa.
La documentación aportada se guarda en la tabla documents (technician_user_id).
review_note: motivo escrito por el ADMIN (obligatorio al rechazar, lo comprueba el servicio).
*/
CREATE TABLE IF NOT EXISTS technician_profiles (
    user_id BIGINT PRIMARY KEY,
    workshop_name VARCHAR(150),
    accreditation_number VARCHAR(100) NOT NULL,
    review_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (reviewed_by) REFERENCES users(id)
);

/* ---------- VEHÍCULOS E HISTORIAL ---------- */
/*
review_status: PENDING (propuesto), APPROVED (publicado) o REJECTED.
created_by es NULL solo en datos cargados por seed.
*/
CREATE TABLE IF NOT EXISTS vehicles (
    vin_number VARCHAR(17) PRIMARY KEY,
    license_plate VARCHAR(15) NOT NULL UNIQUE,
    brand VARCHAR(50),
    model VARCHAR(50),
    manufacturing_year YEAR,
    current_mileage INT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    created_by BIGINT,
    review_status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    review_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    FOREIGN KEY (created_by) REFERENCES users(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS itv (
    inspection_id INT AUTO_INCREMENT PRIMARY KEY,
    vin_number VARCHAR(17) NOT NULL,
    inspection_date DATE,
    completed BOOLEAN DEFAULT FALSE,
    next_inspection_date DATE,
    result VARCHAR(30),
    recorded_mileage INT UNSIGNED,
    submitted_by BIGINT NOT NULL,
    review_status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    review_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    FOREIGN KEY (vin_number)
        REFERENCES vehicles(vin_number)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    FOREIGN KEY (submitted_by) REFERENCES users(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS fines (
    fine_id INT AUTO_INCREMENT PRIMARY KEY,
    vin_number VARCHAR(17) NOT NULL,
    fine_number VARCHAR(50) NOT NULL,
    description VARCHAR(100),
    completed BOOLEAN DEFAULT FALSE,
    fine_date DATE,
    amount DECIMAL(10,2),
    submitted_by BIGINT NOT NULL,
    review_status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    review_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    FOREIGN KEY (vin_number)
        REFERENCES vehicles(vin_number)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    FOREIGN KEY (submitted_by) REFERENCES users(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS repairs (
    repair_id INT AUTO_INCREMENT PRIMARY KEY,
    vin_number VARCHAR(17) NOT NULL,
    repair_type VARCHAR(100) NOT NULL,
    completed BOOLEAN DEFAULT FALSE,
    reason TEXT,
    repair_date DATE,
    workshop VARCHAR(100),
    submitted_by BIGINT NOT NULL,
    review_status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    review_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    FOREIGN KEY (vin_number)
        REFERENCES vehicles(vin_number)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    FOREIGN KEY (submitted_by) REFERENCES users(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS others (
    other_record_id INT AUTO_INCREMENT PRIMARY KEY,
    vin_number VARCHAR(17) NOT NULL,
    description TEXT NOT NULL,
    record_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    submitted_by BIGINT NOT NULL,
    review_status ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    review_note TEXT,
    reviewed_by BIGINT,
    reviewed_at DATETIME,
    FOREIGN KEY (vin_number)
        REFERENCES vehicles(vin_number)
        ON UPDATE CASCADE
        ON DELETE RESTRICT,
    FOREIGN KEY (submitted_by) REFERENCES users(id),
    FOREIGN KEY (reviewed_by) REFERENCES users(id)
);

/* ---------- DOCUMENTOS ---------- */
/*
Metadatos de los archivos. Los bytes se guardan en disco local, nunca en MySQL.
Cada documento pertenece a exactamente un destino: un vehículo, un registro
(ITV, multa, reparación u otro) o un perfil de técnico (lo garantiza el CHECK).
Las claves foráneas no llevan CASCADE a propósito: MySQL no permite un CHECK
sobre columnas con acciones referenciales.
*/
CREATE TABLE IF NOT EXISTS documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uploader_user_id BIGINT NOT NULL,
    storage_key VARCHAR(100) NOT NULL UNIQUE,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    vehicle_vin VARCHAR(17),
    itv_id INT,
    fine_id INT,
    repair_id INT,
    other_record_id INT,
    technician_user_id BIGINT,
    FOREIGN KEY (uploader_user_id) REFERENCES users(id),
    FOREIGN KEY (vehicle_vin) REFERENCES vehicles(vin_number),
    FOREIGN KEY (itv_id) REFERENCES itv(inspection_id),
    FOREIGN KEY (fine_id) REFERENCES fines(fine_id),
    FOREIGN KEY (repair_id) REFERENCES repairs(repair_id),
    FOREIGN KEY (other_record_id) REFERENCES others(other_record_id),
    FOREIGN KEY (technician_user_id) REFERENCES technician_profiles(user_id),
    CONSTRAINT chk_documents_one_target CHECK (
        (vehicle_vin IS NOT NULL) + (itv_id IS NOT NULL) + (fine_id IS NOT NULL)
        + (repair_id IS NOT NULL) + (other_record_id IS NOT NULL)
        + (technician_user_id IS NOT NULL) = 1)
);
