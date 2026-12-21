-- ============================================================================
-- V1: Normalized Initial Schema for Agriculture Management System (MySQL 8.0)
-- ============================================================================

-- 1. Users & Authentication
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT chk_users_role CHECK (role IN ('FARMER', 'ADMIN')),
    CONSTRAINT chk_users_status CHECK (status IN ('PENDING', 'ACTIVE', 'SUSPENDED'))
);

CREATE INDEX idx_users_role_status ON users (role, status);

-- 2. Password Reset Tokens
CREATE TABLE password_reset_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_password_reset_tokens PRIMARY KEY (id),
    CONSTRAINT uq_password_reset_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_reset_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_reset_tokens_user ON password_reset_tokens (user_id);

-- 3. Farmer Profiles
CREATE TABLE farmer_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NULL,
    address_line VARCHAR(255) NULL,
    district VARCHAR(100) NULL,
    state VARCHAR(100) NULL,
    country VARCHAR(100) NOT NULL DEFAULT 'India',
    latitude DECIMAL(9, 6) NULL,
    longitude DECIMAL(9, 6) NULL,
    primary_language VARCHAR(30) NOT NULL DEFAULT 'en',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_farmer_profiles PRIMARY KEY (id),
    CONSTRAINT uq_farmer_profiles_user UNIQUE (user_id),
    CONSTRAINT fk_farmer_profiles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_farmer_profiles_region ON farmer_profiles (state, district);

-- 4. Farm Plots
CREATE TABLE farm_plots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    farmer_id BIGINT NOT NULL,
    plot_name VARCHAR(120) NOT NULL,
    area_value DECIMAL(10, 2) NOT NULL,
    area_unit VARCHAR(20) NOT NULL DEFAULT 'ACRE',
    latitude DECIMAL(9, 6) NULL,
    longitude DECIMAL(9, 6) NULL,
    irrigation_source VARCHAR(60) NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_farm_plots PRIMARY KEY (id),
    CONSTRAINT chk_farm_plots_area CHECK (area_value > 0),
    CONSTRAINT chk_farm_plots_unit CHECK (area_unit IN ('ACRE', 'HECTARE', 'SQ_METER')),
    CONSTRAINT fk_farm_plots_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id) ON DELETE CASCADE
);

CREATE INDEX idx_farm_plots_farmer ON farm_plots (farmer_id);

-- 5. Admin-Managed Soil Reference Benchmarks
CREATE TABLE soil_reference_benchmarks (
    id BIGINT NOT NULL AUTO_INCREMENT,
    soil_type VARCHAR(50) NOT NULL,
    description TEXT NULL,
    water_retention_class VARCHAR(40) NULL,
    ideal_ph_min DECIMAL(4, 2) NULL,
    ideal_ph_max DECIMAL(4, 2) NULL,
    ideal_n_min DECIMAL(8, 2) NULL,
    ideal_n_max DECIMAL(8, 2) NULL,
    ideal_p_min DECIMAL(8, 2) NULL,
    ideal_p_max DECIMAL(8, 2) NULL,
    ideal_k_min DECIMAL(8, 2) NULL,
    ideal_k_max DECIMAL(8, 2) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_soil_ref PRIMARY KEY (id),
    CONSTRAINT uq_soil_ref_type UNIQUE (soil_type),
    CONSTRAINT fk_soil_ref_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL
);

-- 6. Soil Profiles (1:1 per Plot)
CREATE TABLE soil_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    plot_id BIGINT NOT NULL,
    soil_type VARCHAR(50) NOT NULL,
    soil_reference_id BIGINT NULL,
    baseline_moisture_pct DECIMAL(5, 2) NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_soil_profiles PRIMARY KEY (id),
    CONSTRAINT uq_soil_profiles_plot UNIQUE (plot_id),
    CONSTRAINT chk_soil_baseline_moisture CHECK (baseline_moisture_pct IS NULL OR (baseline_moisture_pct >= 0 AND baseline_moisture_pct <= 100)),
    CONSTRAINT fk_soil_profiles_plot FOREIGN KEY (plot_id) REFERENCES farm_plots (id) ON DELETE CASCADE,
    CONSTRAINT fk_soil_profiles_ref FOREIGN KEY (soil_reference_id) REFERENCES soil_reference_benchmarks (id) ON DELETE SET NULL
);

-- 7. Historical Soil Test Readings
CREATE TABLE soil_readings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    soil_profile_id BIGINT NOT NULL,
    ph DECIMAL(4, 2) NULL,
    nitrogen_kg_ha DECIMAL(8, 2) NULL,
    phosphorus_kg_ha DECIMAL(8, 2) NULL,
    potassium_kg_ha DECIMAL(8, 2) NULL,
    moisture_pct DECIMAL(5, 2) NULL,
    source VARCHAR(20) NOT NULL DEFAULT 'MANUAL',
    lab_reference VARCHAR(120) NULL,
    measured_at TIMESTAMP NOT NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_soil_readings PRIMARY KEY (id),
    CONSTRAINT chk_soil_readings_ph CHECK (ph IS NULL OR (ph >= 0 AND ph <= 14)),
    CONSTRAINT chk_soil_readings_n CHECK (nitrogen_kg_ha IS NULL OR nitrogen_kg_ha >= 0),
    CONSTRAINT chk_soil_readings_p CHECK (phosphorus_kg_ha IS NULL OR phosphorus_kg_ha >= 0),
    CONSTRAINT chk_soil_readings_k CHECK (potassium_kg_ha IS NULL OR potassium_kg_ha >= 0),
    CONSTRAINT chk_soil_readings_moisture CHECK (moisture_pct IS NULL OR (moisture_pct >= 0 AND moisture_pct <= 100)),
    CONSTRAINT chk_soil_readings_source CHECK (source IN ('LAB', 'MANUAL', 'SENSOR')),
    CONSTRAINT fk_soil_readings_profile FOREIGN KEY (soil_profile_id) REFERENCES soil_profiles (id) ON DELETE CASCADE
);

CREATE INDEX idx_soil_readings_profile_measured ON soil_readings (soil_profile_id, measured_at);

-- 8. Admin-Managed Master Crop Catalog
CREATE TABLE master_crops (
    id BIGINT NOT NULL AUTO_INCREMENT,
    crop_name VARCHAR(120) NOT NULL,
    scientific_name VARCHAR(150) NULL,
    category VARCHAR(60) NULL,
    typical_season VARCHAR(40) NULL,
    ideal_ph_min DECIMAL(4, 2) NULL,
    ideal_ph_max DECIMAL(4, 2) NULL,
    ideal_temp_min_c DECIMAL(5, 2) NULL,
    ideal_temp_max_c DECIMAL(5, 2) NULL,
    water_requirement VARCHAR(40) NULL,
    typical_duration_days INT NULL,
    cultivation_guidelines TEXT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_master_crops PRIMARY KEY (id),
    CONSTRAINT uq_master_crops_name UNIQUE (crop_name),
    CONSTRAINT fk_master_crops_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL
);

-- 9. Admin-Managed Disease & Pest Reference Knowledge Base
CREATE TABLE disease_pest_reference (
    id BIGINT NOT NULL AUTO_INCREMENT,
    entry_type VARCHAR(20) NOT NULL,
    name VARCHAR(150) NOT NULL,
    affected_crops VARCHAR(255) NULL,
    symptoms TEXT NULL,
    preventive_measures TEXT NULL,
    corrective_measures TEXT NULL,
    severity_level VARCHAR(20) NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_disease_pest_ref PRIMARY KEY (id),
    CONSTRAINT chk_disease_pest_type CHECK (entry_type IN ('DISEASE', 'PEST')),
    CONSTRAINT fk_disease_pest_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_disease_pest_type_name ON disease_pest_reference (entry_type, name);

-- 10. Farmer Crops & Lifecycles
CREATE TABLE crops (
    id BIGINT NOT NULL AUTO_INCREMENT,
    farmer_id BIGINT NOT NULL,
    plot_id BIGINT NOT NULL,
    master_crop_id BIGINT NULL,
    crop_name VARCHAR(120) NOT NULL,
    variety VARCHAR(120) NULL,
    planted_area_value DECIMAL(10, 2) NOT NULL,
    planted_area_unit VARCHAR(20) NOT NULL DEFAULT 'ACRE',
    planting_date DATE NOT NULL,
    expected_harvest_date DATE NULL,
    actual_harvest_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    growth_stage VARCHAR(60) NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_crops PRIMARY KEY (id),
    CONSTRAINT chk_crops_area CHECK (planted_area_value > 0),
    CONSTRAINT chk_crops_status CHECK (status IN ('PLANNED', 'ACTIVE', 'HARVESTED', 'FAILED', 'CANCELLED')),
    CONSTRAINT fk_crops_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_crops_plot FOREIGN KEY (plot_id) REFERENCES farm_plots (id) ON DELETE RESTRICT,
    CONSTRAINT fk_crops_master FOREIGN KEY (master_crop_id) REFERENCES master_crops (id) ON DELETE SET NULL
);

CREATE INDEX idx_crops_farmer_status ON crops (farmer_id, status);
CREATE INDEX idx_crops_plot ON crops (plot_id);

-- 11. Fertilizer Application Logs
CREATE TABLE fertilizer_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    crop_id BIGINT NOT NULL,
    fertilizer_name VARCHAR(120) NOT NULL,
    npk_ratio VARCHAR(30) NULL,
    quantity_value DECIMAL(10, 2) NOT NULL,
    quantity_unit VARCHAR(20) NOT NULL DEFAULT 'KG',
    application_method VARCHAR(60) NULL,
    applied_at DATE NOT NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_fertilizer_logs PRIMARY KEY (id),
    CONSTRAINT chk_fertilizer_qty CHECK (quantity_value > 0),
    CONSTRAINT fk_fertilizer_logs_crop FOREIGN KEY (crop_id) REFERENCES crops (id) ON DELETE CASCADE
);

CREATE INDEX idx_fertilizer_logs_crop_date ON fertilizer_logs (crop_id, applied_at);

-- 12. Irrigation Schedules
CREATE TABLE irrigation_schedules (
    id BIGINT NOT NULL AUTO_INCREMENT,
    crop_id BIGINT NOT NULL,
    scheduled_date DATE NOT NULL,
    scheduled_time TIME NULL,
    water_amount_liters DECIMAL(10, 2) NULL,
    irrigation_method VARCHAR(60) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    completed_at TIMESTAMP NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_irrigation_schedules PRIMARY KEY (id),
    CONSTRAINT chk_irrigation_status CHECK (status IN ('SCHEDULED', 'COMPLETED', 'SKIPPED', 'CANCELLED')),
    CONSTRAINT fk_irrigation_crop FOREIGN KEY (crop_id) REFERENCES crops (id) ON DELETE CASCADE
);

CREATE INDEX idx_irrigation_crop_date_status ON irrigation_schedules (crop_id, scheduled_date, status);

-- 13. Crop Monitoring Logs (Growth, Health, Disease, Pest, Moisture)
CREATE TABLE crop_monitoring_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    crop_id BIGINT NOT NULL,
    growth_stage VARCHAR(60) NULL,
    health_status VARCHAR(30) NOT NULL DEFAULT 'HEALTHY',
    disease_ref_id BIGINT NULL,
    disease_observed VARCHAR(150) NULL,
    pest_observed VARCHAR(150) NULL,
    soil_moisture_pct DECIMAL(5, 2) NULL,
    action_taken TEXT NULL,
    observed_at TIMESTAMP NOT NULL,
    notes TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_crop_monitoring_logs PRIMARY KEY (id),
    CONSTRAINT chk_monitoring_health CHECK (health_status IN ('HEALTHY', 'MODERATE_STRESS', 'SEVERE_STRESS', 'DISEASED', 'PEST_AFFECTED')),
    CONSTRAINT chk_monitoring_moisture CHECK (soil_moisture_pct IS NULL OR (soil_moisture_pct >= 0 AND soil_moisture_pct <= 100)),
    CONSTRAINT fk_monitoring_crop FOREIGN KEY (crop_id) REFERENCES crops (id) ON DELETE CASCADE,
    CONSTRAINT fk_monitoring_disease_ref FOREIGN KEY (disease_ref_id) REFERENCES disease_pest_reference (id) ON DELETE SET NULL
);

CREATE INDEX idx_monitoring_crop_observed ON crop_monitoring_logs (crop_id, observed_at);

-- 14. Crop Images Metadata (Files stored on disk, metadata only in DB)
CREATE TABLE crop_images (
    id BIGINT NOT NULL AUTO_INCREMENT,
    monitoring_log_id BIGINT NOT NULL,
    farmer_id BIGINT NOT NULL,
    storage_key VARCHAR(255) NOT NULL,
    relative_path VARCHAR(500) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    caption VARCHAR(255) NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_crop_images PRIMARY KEY (id),
    CONSTRAINT uq_crop_images_storage_key UNIQUE (storage_key),
    CONSTRAINT chk_crop_images_size CHECK (file_size_bytes > 0),
    CONSTRAINT fk_crop_images_log FOREIGN KEY (monitoring_log_id) REFERENCES crop_monitoring_logs (id) ON DELETE CASCADE,
    CONSTRAINT fk_crop_images_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id) ON DELETE CASCADE
);

CREATE INDEX idx_crop_images_log ON crop_images (monitoring_log_id);
CREATE INDEX idx_crop_images_farmer ON crop_images (farmer_id);

-- 15. Weather Snapshots & Forecasts Cache
CREATE TABLE weather_snapshots (
    id BIGINT NOT NULL AUTO_INCREMENT,
    farmer_id BIGINT NULL,
    latitude DECIMAL(9, 6) NOT NULL,
    longitude DECIMAL(9, 6) NOT NULL,
    provider_name VARCHAR(60) NOT NULL,
    snapshot_type VARCHAR(20) NOT NULL,
    forecast_date DATE NULL,
    temp_current_c DECIMAL(5, 2) NULL,
    temp_min_c DECIMAL(5, 2) NULL,
    temp_max_c DECIMAL(5, 2) NULL,
    humidity_pct DECIMAL(5, 2) NULL,
    rainfall_mm DECIMAL(7, 2) NULL,
    wind_speed_kmh DECIMAL(6, 2) NULL,
    condition_summary VARCHAR(150) NULL,
    raw_payload_json TEXT NULL,
    fetched_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_weather_snapshots PRIMARY KEY (id),
    CONSTRAINT chk_weather_snapshot_type CHECK (snapshot_type IN ('CURRENT', 'DAILY_FORECAST', 'HISTORICAL')),
    CONSTRAINT fk_weather_snapshots_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id) ON DELETE CASCADE
);

CREATE INDEX idx_weather_coord_type_expires ON weather_snapshots (latitude, longitude, snapshot_type, expires_at);
CREATE INDEX idx_weather_farmer ON weather_snapshots (farmer_id);

-- 16. Weather & Climate Alerts
CREATE TABLE weather_alerts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    farmer_id BIGINT NOT NULL,
    alert_type VARCHAR(30) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description TEXT NOT NULL,
    threshold_details VARCHAR(255) NULL,
    valid_from TIMESTAMP NOT NULL,
    valid_until TIMESTAMP NULL,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_weather_alerts PRIMARY KEY (id),
    CONSTRAINT chk_weather_alert_type CHECK (alert_type IN ('HEAVY_RAIN', 'DROUGHT', 'HEATWAVE', 'FROST', 'STORM')),
    CONSTRAINT chk_weather_alert_severity CHECK (severity IN ('INFO', 'WARNING', 'CRITICAL')),
    CONSTRAINT fk_weather_alerts_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id) ON DELETE CASCADE
);

CREATE INDEX idx_weather_alerts_farmer_valid ON weather_alerts (farmer_id, valid_from);

-- 17. AI Recommendation History & Audit Trail
CREATE TABLE recommendations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    farmer_id BIGINT NOT NULL,
    plot_id BIGINT NULL,
    crop_id BIGINT NULL,
    rec_type VARCHAR(30) NOT NULL,
    input_snapshot_json TEXT NOT NULL,
    output_json TEXT NOT NULL,
    summary_text TEXT NULL,
    model_version VARCHAR(80) NOT NULL,
    is_fallback BOOLEAN NOT NULL DEFAULT FALSE,
    warnings_text TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_recommendations PRIMARY KEY (id),
    CONSTRAINT chk_recommendations_type CHECK (rec_type IN ('CROP', 'FERTILIZER', 'IRRIGATION', 'CLIMATE')),
    CONSTRAINT fk_recommendations_farmer FOREIGN KEY (farmer_id) REFERENCES farmer_profiles (id) ON DELETE CASCADE,
    CONSTRAINT fk_recommendations_plot FOREIGN KEY (plot_id) REFERENCES farm_plots (id) ON DELETE SET NULL,
    CONSTRAINT fk_recommendations_crop FOREIGN KEY (crop_id) REFERENCES crops (id) ON DELETE SET NULL
);

CREATE INDEX idx_recommendations_farmer_type_created ON recommendations (farmer_id, rec_type, created_at);

-- 18. User Notifications & Reminders
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    category VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    is_demo BOOLEAN NOT NULL DEFAULT FALSE,
    dedupe_key VARCHAR(190) NULL,
    scheduled_for TIMESTAMP NULL,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT uq_notifications_dedupe UNIQUE (dedupe_key),
    CONSTRAINT chk_notifications_category CHECK (category IN ('WEATHER_ALERT', 'IRRIGATION_REMINDER', 'FERTILIZER_REMINDER', 'PEST_CHECK', 'HARVEST_WINDOW', 'SYSTEM')),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_notifications_user_read_created ON notifications (user_id, is_read, created_at);

-- 19. System & Admin Audit Logs
CREATE TABLE audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80) NULL,
    details_json TEXT NULL,
    ip_address VARCHAR(64) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_audit_logs PRIMARY KEY (id),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX idx_audit_logs_actor_created ON audit_logs (actor_user_id, created_at);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity_type, entity_id);
