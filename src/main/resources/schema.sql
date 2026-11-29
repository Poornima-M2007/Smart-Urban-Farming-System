-- Schema for Smart Urban Farming and Microclimate Monitoring System

CREATE TABLE IF NOT EXISTS crops (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    variety VARCHAR(100),
    optimal_temp_min DOUBLE NOT NULL,
    optimal_temp_max DOUBLE NOT NULL,
    optimal_humidity_min DOUBLE NOT NULL,
    optimal_humidity_max DOUBLE NOT NULL,
    optimal_moisture_min DOUBLE NOT NULL,
    optimal_moisture_max DOUBLE NOT NULL,
    planted_date DATE,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sensor_readings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    crop_id INT NOT NULL,
    temperature_celsius DOUBLE NOT NULL,
    humidity_percent DOUBLE NOT NULL,
    soil_moisture_percent DOUBLE NOT NULL,
    light_intensity_lux DOUBLE NOT NULL,
    simulated BOOLEAN NOT NULL DEFAULT FALSE,
    recorded_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sensor_crop FOREIGN KEY (crop_id) REFERENCES crops(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS irrigation_records (
    id INT AUTO_INCREMENT PRIMARY KEY,
    crop_id INT NOT NULL,
    water_amount_liters DOUBLE NOT NULL,
    method VARCHAR(60) NOT NULL,
    status VARCHAR(30) NOT NULL,
    irrigated_at TIMESTAMP NOT NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_irrigation_crop FOREIGN KEY (crop_id) REFERENCES crops(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS alerts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    crop_id INT NOT NULL,
    alert_type VARCHAR(40) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    message VARCHAR(500) NOT NULL,
    acknowledged BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_alert_crop FOREIGN KEY (crop_id) REFERENCES crops(id) ON DELETE CASCADE
);
