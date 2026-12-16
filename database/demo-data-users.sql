USE authentifpcar;

INSERT IGNORE INTO users (username, email, password_hash, role, account_status, enabled)
VALUES
('admin', 'admin@ejemplo.com',
 '$2b$10$laQe5sYyp9Sabw1c2CqhvOFALhOgevmIUmPMSBNnYABWePn1tERMO',
 'ADMIN', 'ACTIVE', TRUE),
('individual1', 'individual1@ejemplo.com',
 '$2b$10$laQe5sYyp9Sabw1c2CqhvOFALhOgevmIUmPMSBNnYABWePn1tERMO',
 'INDIVIDUAL', 'ACTIVE', TRUE),
('tecnico1', 'tecnico1@ejemplo.com',
 '$2b$10$laQe5sYyp9Sabw1c2CqhvOFALhOgevmIUmPMSBNnYABWePn1tERMO',
 'TECHNICIAN', 'PENDING', TRUE);

INSERT IGNORE INTO technician_profiles (user_id, workshop_name, accreditation_number)
SELECT id, 'Taller Demo', 'ACR-DEMO-001' FROM users WHERE username = 'tecnico1';

USE authentifpcar;
UPDATE users
SET password_hash = '$2a$10$gov6UlmHzSDOJDZuFk3H3uBDYylOA7pW/c.n7kw5s5Owbcs772OLC'
WHERE username = 'admin';
