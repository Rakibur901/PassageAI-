from uuid import UUID

from fastapi.testclient import TestClient

from app.main import app

client = TestClient(app)


def test_health_returns_status_and_timestamp() -> None:
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json()["status"] == "ok"
    assert response.json()["timestamp"]
    assert str(UUID(response.headers["X-Request-Id"])) == response.headers["X-Request-Id"]
