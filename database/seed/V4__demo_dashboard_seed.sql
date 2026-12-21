-- ============================================================================
-- V4: Clearly Marked Local Demo Weather & AI Recommendation Seed Records
-- Attached to V2 demo farmer (farmer_id = 1) for database verification.
-- ============================================================================

INSERT INTO weather_snapshots (
    id, farmer_id, latitude, longitude, provider_name, snapshot_type,
    forecast_date, temp_current_c, temp_min_c, temp_max_c, humidity_pct,
    rainfall_mm, wind_speed_kmh, condition_summary, raw_payload_json,
    fetched_at, expires_at
) VALUES (
    1, 1, 19.997453, 73.789802, 'DEMO_SEED', 'CURRENT',
    DATE '2026-12-10', 27.40, 18.20, 31.10, 56.00,
    0.00, 9.50, '[DEMO] Clear sky with mild dry breeze', '{"demo":true}',
    CURRENT_TIMESTAMP, TIMESTAMP '2026-12-31 23:59:59'
);

INSERT INTO weather_alerts (
    id, farmer_id, alert_type, severity, title, description,
    threshold_details, valid_from, valid_until, is_demo
) VALUES (
    1, 1, 'DROUGHT', 'INFO', '[DEMO] Dry-Spell Monitoring Notice',
    'Sample demo alert: monitor root-zone moisture on North Demo Plot during dry winter days.',
    'DEMO_THRESHOLD: 0mm rainfall', CURRENT_TIMESTAMP, TIMESTAMP '2026-12-31 23:59:59', TRUE
);

INSERT INTO recommendations (
    id, farmer_id, plot_id, crop_id, rec_type, input_snapshot_json,
    output_json, summary_text, model_version, is_fallback, warnings_text
) VALUES (
    1, 1, 1, 1, 'IRRIGATION',
    '{"demo":true,"soilType":"LOAMY","moisturePct":44.0,"crop":"Tomato"}',
    '{"demo":true,"action":"MONITOR","note":"Maintain drip schedule; moisture is within target range."}',
    '[DEMO] Soil moisture (44%) is adequate for vegetative Tomato; continue routine monitoring.',
    'demo-seed-v0', TRUE,
    'Sample demo record only. Live ML predictions will be generated in Step 10-12.'
);
