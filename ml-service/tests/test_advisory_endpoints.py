from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_fertilizer_known_crop_with_zero_vs_missing_inputs() -> None:
    res = client.post(
        "/recommend/fertilizer",
        json={
            "crop_name": "Wheat",
            "growth_stage": "VEGETATIVE",
            "soil_type": "LOAMY",
            "nitrogen": 0.0,
            "phosphorus": None,
            "potassium": 180.0,
            "ph": 5.1,
        },
    )
    assert res.status_code == 200
    data = res.json()
    assert data["is_rules_based"] is True
    assert data["nutrient_gaps"]["nitrogen"] == "LOW"
    assert data["nutrient_gaps"]["phosphorus"] == "UNKNOWN"
    assert data["nutrient_gaps"]["potassium"] == "ADEQUATE"
    assert data["units"]["nitrogen"] == "kg/ha"
    assert "acidic" in (data["ph_guidance"] or "").lower()
    assert any("phosphorus" in w.lower() for w in data["warnings"])


def test_fertilizer_unknown_crop_never_invents_dosage() -> None:
    res = client.post(
        "/recommend/fertilizer",
        json={"crop_name": "Dragonfruit", "nitrogen": 50.0, "ph": 6.5},
    )
    assert res.status_code == 200
    data = res.json()
    assert data["is_rules_based"] is True
    assert data["nutrient_gaps"]["nitrogen"] == "UNBENCHMARKED"
    assert any("not present in the local rule table" in w.lower() for w in data["warnings"])


def test_irrigation_boundary_and_missing_cases() -> None:
    # 1. Missing both moisture and rainfall -> MONITOR + warnings
    missing_res = client.post(
        "/recommend/irrigation",
        json={"crop_name": "Tomato", "growth_stage": "FLOWERING"},
    )
    assert missing_res.status_code == 200
    assert missing_res.json()["action"] == "MONITOR"
    assert len(missing_res.json()["warnings"]) >= 2

    # 2. Heavy forecast rain -> HOLD even with moderate moisture
    rain_res = client.post(
        "/recommend/irrigation",
        json={
            "crop_name": "Tomato",
            "soil_moisture": 28.0,
            "forecast_rain_mm": 32.0,
        },
    )
    assert rain_res.status_code == 200
    assert rain_res.json()["action"] == "HOLD"

    # 3. High moisture boundary -> HOLD
    wet_res = client.post(
        "/recommend/irrigation",
        json={"crop_name": "Rice", "soil_moisture": 85.0, "forecast_rain_mm": 0.0},
    )
    assert wet_res.status_code == 200
    assert wet_res.json()["action"] == "HOLD"

    # 4. Zero moisture + hot weather -> IRRIGATE (HIGH urgency)
    dry_res = client.post(
        "/recommend/irrigation",
        json={
            "crop_name": "Maize",
            "growth_stage": "FLOWERING",
            "soil_type": "SANDY",
            "soil_moisture": 0.0,
            "temperature": 37.5,
            "forecast_rain_mm": 0.0,
        },
    )
    assert dry_res.status_code == 200
    dry_data = dry_res.json()
    assert dry_data["action"] == "IRRIGATE"
    assert dry_data["urgency"] == "HIGH"
    assert "morning or late evening" in dry_data["schedule_note"].lower()


def test_advisory_validation_rejects_out_of_range_inputs() -> None:
    bad_ph = client.post("/recommend/fertilizer", json={"crop_name": "Wheat", "ph": 15.0})
    assert bad_ph.status_code == 422

    bad_moisture = client.post(
        "/recommend/irrigation",
        json={"crop_name": "Wheat", "soil_moisture": 120.0},
    )
    assert bad_moisture.status_code == 422
