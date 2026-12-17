-- SheRoute Database Schema
-- Database: sheroute_db
-- Engine: MySQL 8.0+

CREATE DATABASE IF NOT EXISTS sheroute_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE sheroute_db;

-- 1. Users table
CREATE TABLE IF NOT EXISTS users (
  user_id INT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(160) NOT NULL UNIQUE,
  phone VARCHAR(25) NOT NULL,
  password VARCHAR(255) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_users_email (email)
) ENGINE=InnoDB;

-- 2. Emergency contacts table
CREATE TABLE IF NOT EXISTS emergency_contacts (
  contact_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  contact_name VARCHAR(120) NOT NULL,
  phone_number VARCHAR(25) NOT NULL,
  relationship VARCHAR(60) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_contacts_user
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  INDEX idx_contacts_user (user_id)
) ENGINE=InnoDB;

-- 3. Journeys table
CREATE TABLE IF NOT EXISTS journeys (
  journey_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  start_location VARCHAR(255) NOT NULL,
  destination VARCHAR(255) NOT NULL,
  distance DECIMAL(8, 2) NOT NULL COMMENT 'Distance in kilometers',
  estimated_time INT NOT NULL COMMENT 'Estimated travel time in minutes',
  selected_route VARCHAR(120) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_journeys_user
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  INDEX idx_journeys_user_created (user_id, created_at)
) ENGINE=InnoDB;

-- 4. Route safety data table
CREATE TABLE IF NOT EXISTS route_safety_data (
  safety_id INT AUTO_INCREMENT PRIMARY KEY,
  route_id VARCHAR(80) NOT NULL UNIQUE,
  route_name VARCHAR(120) NOT NULL,
  lighting_information VARCHAR(255) NOT NULL,
  lighting_score TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0 to 100 indicative scale',
  reported_concerns INT UNSIGNED NOT NULL DEFAULT 0,
  concern_summary VARCHAR(255) NOT NULL,
  nearby_police_stations INT UNSIGNED NOT NULL DEFAULT 0,
  nearby_hospitals INT UNSIGNED NOT NULL DEFAULT 0,
  public_facilities INT UNSIGNED NOT NULL DEFAULT 0,
  data_source_label VARCHAR(120) NOT NULL DEFAULT 'Sample Demonstration Data',
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 5. Location sharing table
CREATE TABLE IF NOT EXISTS location_sharing (
  sharing_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  latitude DECIMAL(10, 7) NULL,
  longitude DECIMAL(10, 7) NULL,
  sharing_status ENUM('active', 'stopped') NOT NULL DEFAULT 'stopped',
  shared_with_contacts TEXT NULL COMMENT 'JSON array of selected contact IDs',
  started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_location_user
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  INDEX idx_location_user_status (user_id, sharing_status)
) ENGINE=InnoDB;

-- 6. SOS event audit log table (demonstration / simulated alert log)
CREATE TABLE IF NOT EXISTS sos_logs (
  sos_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  latitude DECIMAL(10, 7) NULL,
  longitude DECIMAL(10, 7) NULL,
  note VARCHAR(255) NULL,
  notified_contacts_count INT UNSIGNED NOT NULL DEFAULT 0,
  status ENUM('prepared', 'simulated_alert') NOT NULL DEFAULT 'simulated_alert',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_sos_user
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- 7. Community route feedback table
CREATE TABLE IF NOT EXISTS route_feedback (
  feedback_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  route_id VARCHAR(80) NOT NULL,
  route_name VARCHAR(120) NOT NULL,
  route_rating TINYINT UNSIGNED NOT NULL COMMENT '1 to 5 rating',
  experience_summary VARCHAR(255) NOT NULL,
  broken_streetlights ENUM('none', 'some', 'many') NOT NULL DEFAULT 'none',
  has_route_problem BOOLEAN NOT NULL DEFAULT FALSE,
  problem_details VARCHAR(255) NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_feedback_user
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  INDEX idx_feedback_route (route_id, created_at)
) ENGINE=InnoDB;

-- Seed sample route safety indicator records (clearly labeled as sample data)
INSERT INTO route_safety_data
  (route_id, route_name, lighting_information, lighting_score, reported_concerns, concern_summary, nearby_police_stations, nearby_hospitals, public_facilities, data_source_label)
VALUES
  ('route-well-lit-corridor', 'Main Avenue Well-Lit Corridor', 'Continuous LED street lighting reported along major intersections', 88, 1, '1 minor visibility report near side lane (Sample)', 3, 2, 14, 'Sample Demonstration Data'),
  ('route-transit-hub', 'Civic Transit & Market Route', 'Moderate lighting with busy commercial zones until 10:30 PM', 76, 2, '2 crowd/congestion reports near bus depot (Sample)', 2, 3, 18, 'Sample Demonstration Data'),
  ('route-shortcut-park', 'Park Perimeter Shortcut', 'Partial lighting; unlit segments after dusk along eastern stretch', 46, 5, '5 low-visibility & isolated stretch reports (Sample)', 1, 1, 4, 'Sample Demonstration Data')
ON DUPLICATE KEY UPDATE
  route_name = VALUES(route_name),
  lighting_information = VALUES(lighting_information),
  lighting_score = VALUES(lighting_score),
  reported_concerns = VALUES(reported_concerns),
  concern_summary = VALUES(concern_summary),
  nearby_police_stations = VALUES(nearby_police_stations),
  nearby_hospitals = VALUES(nearby_hospitals),
  public_facilities = VALUES(public_facilities),
  data_source_label = VALUES(data_source_label);
