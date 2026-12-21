-- ============================================================================
-- V2: Reference Data & Safe Local Development Demo Seed Data
-- Note: No plaintext passwords are stored. Demo accounts use a locked sentinel
-- hash until Step 03 configures BCrypt authentication seeding.
-- ============================================================================

-- Soil Reference Benchmarks (Alluvial, Black, Red, Sandy, Loamy)
INSERT INTO soil_reference_benchmarks (
    id, soil_type, description, water_retention_class,
    ideal_ph_min, ideal_ph_max, ideal_n_min, ideal_n_max,
    ideal_p_min, ideal_p_max, ideal_k_min, ideal_k_max, is_active
) VALUES
    (1, 'ALLUVIAL', 'Fertile river-basin soil rich in potash and lime, suitable for rice, wheat, and sugarcane.', 'MEDIUM_HIGH', 6.50, 7.80, 120.00, 240.00, 25.00, 55.00, 140.00, 280.00, TRUE),
    (2, 'BLACK', 'Clay-rich moisture-retentive regur soil suited for cotton, soybean, and pulses.', 'HIGH', 6.80, 8.20, 100.00, 220.00, 20.00, 50.00, 180.00, 340.00, TRUE),
    (3, 'RED', 'Iron-rich porous soil common in semi-arid regions, responsive to organic matter and irrigation.', 'LOW_MEDIUM', 5.50, 6.80, 90.00, 180.00, 20.00, 45.00, 110.00, 220.00, TRUE),
    (4, 'SANDY', 'Coarse-textured fast-draining soil requiring frequent light irrigation and split fertilization.', 'LOW', 5.80, 7.20, 80.00, 160.00, 18.00, 40.00, 90.00, 190.00, TRUE),
    (5, 'LOAMY', 'Balanced sand-silt-clay mixture ideal for diverse vegetables, cereals, and horticultural crops.', 'MEDIUM', 6.00, 7.50, 110.00, 220.00, 25.00, 55.00, 130.00, 260.00, TRUE);

-- Master Crop Catalog
INSERT INTO master_crops (
    id, crop_name, scientific_name, category, typical_season,
    ideal_ph_min, ideal_ph_max, ideal_temp_min_c, ideal_temp_max_c,
    water_requirement, typical_duration_days, cultivation_guidelines, is_active
) VALUES
    (1, 'Rice', 'Oryza sativa', 'CEREAL', 'KHARIF', 5.50, 7.00, 20.00, 35.00, 'HIGH', 125, 'Maintain shallow standing water during vegetative phase; drain before harvest.', TRUE),
    (2, 'Wheat', 'Triticum aestivum', 'CEREAL', 'RABI', 6.00, 7.50, 12.00, 25.00, 'MEDIUM', 120, 'Critical irrigation at crown root initiation (21 days) and flowering.', TRUE),
    (3, 'Maize', 'Zea mays', 'CEREAL', 'KHARIF', 5.80, 7.20, 18.00, 32.00, 'MEDIUM', 100, 'Avoid waterlogging in early seedling stage; apply split nitrogen doses.', TRUE),
    (4, 'Cotton', 'Gossypium hirsutum', 'CASH_CROP', 'KHARIF', 6.00, 8.00, 21.00, 35.00, 'MEDIUM', 165, 'Monitor bollworm incidence and avoid excess late nitrogen.', TRUE),
    (5, 'Tomato', 'Solanum lycopersicum', 'VEGETABLE', 'ALL_SEASON', 6.00, 7.00, 18.00, 29.00, 'MEDIUM', 90, 'Use drip irrigation and staking; monitor early/late blight under high humidity.', TRUE);

-- Disease & Pest Reference Knowledge Base
INSERT INTO disease_pest_reference (
    id, entry_type, name, affected_crops, symptoms, preventive_measures, corrective_measures, severity_level, is_active
) VALUES
    (1, 'DISEASE', 'Rice Leaf Blast', 'Rice', 'Spindle-shaped necrotic lesions with gray centers on leaves.', 'Use resistant varieties, balanced nitrogen, and avoid dense planting.', 'Consult local extension officer for labeled fungicide timing.', 'HIGH', TRUE),
    (2, 'DISEASE', 'Tomato Late Blight', 'Tomato', 'Dark water-soaked lesions on leaves and stems during humid weather.', 'Ensure air circulation, avoid overhead watering at dusk, remove infected debris.', 'Isolate affected plants and apply recommended copper/blight control.', 'HIGH', TRUE),
    (3, 'PEST', 'Aphids', 'Wheat, Cotton, Tomato', 'Curling leaves, sticky honeydew, stunted young shoots.', 'Encourage natural predators (ladybugs), remove weed hosts.', 'Use neem-based spray or threshold-based pest control.', 'MEDIUM', TRUE),
    (4, 'PEST', 'Stem Borer', 'Rice, Maize', 'Dead hearts in vegetative stage and white ears at panicle stage.', 'Destroy stubble after harvest, use pheromone traps for monitoring.', 'Apply targeted biocontrol or recommended threshold treatment.', 'HIGH', TRUE);

-- Local Demo Users (non-login locked sentinel hash until Step 03 Auth seeding)
INSERT INTO users (id, email, password_hash, role, status, email_verified) VALUES
    (1, 'admin.demo@agrms.local', '!LOCKED_DEMO_ACCOUNT_SET_HASH_IN_STEP03!', 'ADMIN', 'ACTIVE', TRUE),
    (2, 'farmer.demo@agrms.local', '!LOCKED_DEMO_ACCOUNT_SET_HASH_IN_STEP03!', 'FARMER', 'ACTIVE', TRUE);

INSERT INTO farmer_profiles (
    id, user_id, full_name, phone, address_line, district, state, country, latitude, longitude, primary_language
) VALUES
    (1, 2, 'Demo Farmer', '+91-9000000000', 'Plot 12, Demo Village', 'Nashik', 'Maharashtra', 'India', 19.997453, 73.789802, 'en');

INSERT INTO farm_plots (
    id, farmer_id, plot_name, area_value, area_unit, latitude, longitude, irrigation_source, notes
) VALUES
    (1, 1, 'North Demo Plot', 2.50, 'ACRE', 19.997453, 73.789802, 'Drip + Borewell', 'Demo plot for local development');

INSERT INTO soil_profiles (id, plot_id, soil_type, soil_reference_id, baseline_moisture_pct, notes) VALUES
    (1, 1, 'LOAMY', 5, 42.50, 'Demo baseline soil profile');

INSERT INTO soil_readings (
    id, soil_profile_id, ph, nitrogen_kg_ha, phosphorus_kg_ha, potassium_kg_ha, moisture_pct, source, lab_reference, measured_at, notes
) VALUES
    (1, 1, 6.70, 145.00, 38.00, 195.00, 44.00, 'LAB', 'DEMO-LAB-001', CURRENT_TIMESTAMP, 'Initial demo lab soil reading');

INSERT INTO crops (
    id, farmer_id, plot_id, master_crop_id, crop_name, variety,
    planted_area_value, planted_area_unit, planting_date, expected_harvest_date,
    status, growth_stage, notes
) VALUES
    (1, 1, 1, 5, 'Tomato', 'Arka Rakshak (Demo)', 1.50, 'ACRE', DATE '2026-11-15', DATE '2027-02-15', 'ACTIVE', 'VEGETATIVE', 'Demo active crop record');

INSERT INTO crop_monitoring_logs (
    id, crop_id, growth_stage, health_status, soil_moisture_pct, action_taken, observed_at, notes
) VALUES
    (1, 1, 'VEGETATIVE', 'HEALTHY', 43.00, 'Routine inspection completed', CURRENT_TIMESTAMP, 'Demo monitoring entry');

INSERT INTO notifications (
    id, user_id, category, title, message, is_read, is_demo, dedupe_key
) VALUES
    (1, 2, 'SYSTEM', 'Demo Workspace Ready', 'Sample demo plot, soil profile, and crop records loaded for local development.', FALSE, TRUE, 'demo-welcome-user-2');
