from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_health_and_version_endpoints() -> None:
    health = client.get("/health")
    assert health.status_code == 200
    payload = health.json()
    assert payload["status"] == "UP"
    assert payload["service"] == "agr-ms-ml-service"
    assert "model_ready" in payload
    assert "fallback_active" in payload

    version = client.get("/version")
    assert version.status_code == 200
    v_payload = version.json()
    assert "provenance" in v_payload
    assert "model_version" in v_payload["provenance"]
