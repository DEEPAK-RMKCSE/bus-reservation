-- ============================================
--   BUS RESERVATION SYSTEM - DATABASE SCHEMA
-- ============================================

CREATE DATABASE IF NOT EXISTS bus_reservation_db;
USE bus_reservation_db;

-- ─────────────────────────────────────────────
-- TABLE: users
-- ─────────────────────────────────────────────
CREATE TABLE users (
    user_id      INT AUTO_INCREMENT PRIMARY KEY,
    full_name    VARCHAR(100)        NOT NULL,
    email        VARCHAR(100) UNIQUE NOT NULL,
    phone        VARCHAR(15)         NOT NULL,
    password     VARCHAR(255)        NOT NULL,  -- bcrypt hash
    role         ENUM('USER','ADMIN') DEFAULT 'USER',
    created_at   TIMESTAMP           DEFAULT CURRENT_TIMESTAMP
);

-- ─────────────────────────────────────────────
-- TABLE: buses
-- ─────────────────────────────────────────────
CREATE TABLE buses (
    bus_id       INT AUTO_INCREMENT PRIMARY KEY,
    bus_number   VARCHAR(20)  UNIQUE NOT NULL,
    bus_name     VARCHAR(100)        NOT NULL,
    bus_type     ENUM('AC','NON_AC','SLEEPER','SEMI_SLEEPER') NOT NULL,
    total_seats  INT                 NOT NULL DEFAULT 40,
    amenities    VARCHAR(255),
    is_active    BOOLEAN             DEFAULT TRUE
);

-- ─────────────────────────────────────────────
-- TABLE: routes
-- ─────────────────────────────────────────────
CREATE TABLE routes (
    route_id     INT AUTO_INCREMENT PRIMARY KEY,
    source       VARCHAR(100) NOT NULL,
    destination  VARCHAR(100) NOT NULL,
    distance_km  DECIMAL(8,2),
    base_fare    DECIMAL(8,2) NOT NULL
);

-- ─────────────────────────────────────────────
-- TABLE: schedules
-- ─────────────────────────────────────────────
CREATE TABLE schedules (
    schedule_id      INT AUTO_INCREMENT PRIMARY KEY,
    bus_id           INT         NOT NULL,
    route_id         INT         NOT NULL,
    departure_time   DATETIME    NOT NULL,
    arrival_time     DATETIME    NOT NULL,
    available_seats  INT         NOT NULL,
    fare             DECIMAL(8,2) NOT NULL,
    status           ENUM('SCHEDULED','DEPARTED','ARRIVED','CANCELLED') DEFAULT 'SCHEDULED',
    FOREIGN KEY (bus_id)   REFERENCES buses(bus_id)  ON DELETE CASCADE,
    FOREIGN KEY (route_id) REFERENCES routes(route_id) ON DELETE CASCADE
);

-- ─────────────────────────────────────────────
-- TABLE: seats
-- ─────────────────────────────────────────────
CREATE TABLE seats (
    seat_id      INT AUTO_INCREMENT PRIMARY KEY,
    schedule_id  INT         NOT NULL,
    seat_number  VARCHAR(10) NOT NULL,
    seat_type    ENUM('WINDOW','AISLE','MIDDLE') DEFAULT 'AISLE',
    is_booked    BOOLEAN     DEFAULT FALSE,
    FOREIGN KEY (schedule_id) REFERENCES schedules(schedule_id) ON DELETE CASCADE,
    UNIQUE KEY uq_schedule_seat (schedule_id, seat_number)
);

-- ─────────────────────────────────────────────
-- TABLE: bookings
-- ─────────────────────────────────────────────
CREATE TABLE bookings (
    booking_id      INT AUTO_INCREMENT PRIMARY KEY,
    user_id         INT         NOT NULL,
    schedule_id     INT         NOT NULL,
    booking_date    TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    total_amount    DECIMAL(8,2) NOT NULL,
    status          ENUM('CONFIRMED','CANCELLED','PENDING') DEFAULT 'PENDING',
    pnr_number      VARCHAR(20) UNIQUE NOT NULL,
    FOREIGN KEY (user_id)     REFERENCES users(user_id)      ON DELETE CASCADE,
    FOREIGN KEY (schedule_id) REFERENCES schedules(schedule_id) ON DELETE CASCADE
);

-- ─────────────────────────────────────────────
-- TABLE: booking_passengers
-- ─────────────────────────────────────────────
CREATE TABLE booking_passengers (
    passenger_id  INT AUTO_INCREMENT PRIMARY KEY,
    booking_id    INT         NOT NULL,
    seat_id       INT         NOT NULL,
    name          VARCHAR(100) NOT NULL,
    age           INT         NOT NULL,
    gender        ENUM('MALE','FEMALE','OTHER') NOT NULL,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE,
    FOREIGN KEY (seat_id)    REFERENCES seats(seat_id)       ON DELETE CASCADE
);

-- ─────────────────────────────────────────────
-- TABLE: payments
-- ─────────────────────────────────────────────
CREATE TABLE payments (
    payment_id      INT AUTO_INCREMENT PRIMARY KEY,
    booking_id      INT         NOT NULL UNIQUE,
    amount          DECIMAL(8,2) NOT NULL,
    payment_method  ENUM('CREDIT_CARD','DEBIT_CARD','UPI','NET_BANKING') NOT NULL,
    transaction_id  VARCHAR(100) UNIQUE NOT NULL,
    status          ENUM('SUCCESS','FAILED','PENDING','REFUNDED') DEFAULT 'PENDING',
    paid_at         TIMESTAMP   DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (booking_id) REFERENCES bookings(booking_id) ON DELETE CASCADE
);

-- ─────────────────────────────────────────────
-- SEED DATA
-- ─────────────────────────────────────────────
INSERT INTO users (full_name, email, phone, password, role) VALUES
('Admin User',  'admin@busreserve.com', '9999999999', '$2a$10$adminHashedPassword', 'ADMIN'),
('John Doe',    'john@example.com',    '9876543210', '$2a$10$userHashedPassword1',  'USER'),
('Jane Smith',  'jane@example.com',    '9876543211', '$2a$10$userHashedPassword2',  'USER');

INSERT INTO buses (bus_number, bus_name, bus_type, total_seats, amenities) VALUES
('TN01AB1234', 'Royal Cruiser',   'AC',          40, 'WiFi,Charging,Water Bottle'),
('TN02CD5678', 'Night Rider',     'SLEEPER',     36, 'Blanket,Pillow,Charging'),
('TN03EF9012', 'Express Connect', 'NON_AC',      45, 'Water Bottle'),
('TN04GH3456', 'Comfort Plus',    'SEMI_SLEEPER',40, 'Charging,Snacks');

INSERT INTO routes (source, destination, distance_km, base_fare) VALUES
('Chennai',   'Bangalore',  350.00, 450.00),
('Chennai',   'Coimbatore', 500.00, 600.00),
('Bangalore', 'Hyderabad',  570.00, 700.00),
('Mumbai',    'Pune',       150.00, 250.00),
('Delhi',     'Jaipur',     280.00, 350.00);

INSERT INTO schedules (bus_id, route_id, departure_time, arrival_time, available_seats, fare) VALUES
(1, 1, '2026-06-10 07:00:00', '2026-06-10 13:00:00', 40, 550.00),
(2, 1, '2026-06-10 22:00:00', '2026-06-11 04:00:00', 36, 480.00),
(3, 2, '2026-06-10 06:00:00', '2026-06-10 14:00:00', 45, 650.00),
(4, 3, '2026-06-10 18:00:00', '2026-06-11 01:00:00', 40, 750.00),
(1, 4, '2026-06-11 08:00:00', '2026-06-11 11:00:00', 40, 300.00);
