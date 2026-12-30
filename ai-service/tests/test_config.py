import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from fastapi.testclient import TestClient

from app.config import get_settings, load_env_file
from app.main import app


class LoadEnvFileTests(unittest.TestCase):
    def setUp(self) -> None:
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.path = Path(directory.name) / ".env"

    def test_values_are_loaded_and_comments_skipped(self) -> None:
        self.path.write_text(
            '# AI_MODEL=ignored\n\nAI_API_KEY="test-key"\n', encoding="utf-8"
        )
        with patch.dict(os.environ, {}, clear=True):
            load_env_file(self.path)
            settings = get_settings()
        self.assertTrue(settings.provider_configured)
        self.assertEqual(settings.ai_api_key, "test-key")
        self.assertEqual(settings.ai_model, "gpt-4o-mini")

    def test_real_environment_wins(self) -> None:
        self.path.write_text("AI_API_KEY=from-file\n", encoding="utf-8")
        with patch.dict(os.environ, {"AI_API_KEY": ""}, clear=True):
            load_env_file(self.path)
            self.assertFalse(get_settings().provider_configured)

    def test_a_missing_file_is_ignored(self) -> None:
        load_env_file(self.path)


class InternalApiKeyMiddlewareTests(unittest.TestCase):
    def setUp(self) -> None:
        self.client = TestClient(app)

    def test_health_is_public_even_when_internal_key_is_set(self) -> None:
        with patch.dict(os.environ, {"AI_INTERNAL_API_KEY": "secret-123"}, clear=True):
            response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)

    def test_ai_routes_reject_missing_or_wrong_internal_key(self) -> None:
        payload = {"documentType": "SOP", "profile": {"fullName": "Alex"}}
        with patch.dict(os.environ, {"AI_INTERNAL_API_KEY": "secret-123"}, clear=True):
            missing = self.client.post("/ai/documents/generate", json=payload)
            wrong = self.client.post(
                "/ai/documents/generate",
                json=payload,
                headers={"X-Internal-Api-Key": "wrong"},
            )
            valid = self.client.post(
                "/ai/documents/generate",
                json=payload,
                headers={"X-Internal-Api-Key": "secret-123"},
            )
        self.assertEqual(missing.status_code, 401)
        self.assertEqual(wrong.status_code, 401)
        self.assertEqual(valid.status_code, 200)


if __name__ == "__main__":
    unittest.main()
