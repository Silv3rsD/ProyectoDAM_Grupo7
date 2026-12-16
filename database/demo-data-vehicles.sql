USE authentifpcar;

INSERT IGNORE INTO vehicles
    (vin_number, license_plate, brand, model, manufacturing_year, current_mileage, created_by, review_status, reviewed_by, reviewed_at)
VALUES
('WVWZZZ1JZXW000001', '1234ABC', 'Toyota', 'Corolla', 2020, 68500,
 NULL, 'APPROVED', (SELECT id FROM users WHERE username = 'admin'), NOW()),
('WVWZZZ1JZXW000002', '5678DEF', 'Seat', 'Ibiza', 2018, 92000,
 (SELECT id FROM users WHERE username = 'individual1'), 'PENDING', NULL, NULL);
