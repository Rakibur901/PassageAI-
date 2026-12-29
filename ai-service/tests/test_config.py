import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from app.config import get_settings, load_env_file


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


if __name__ == "__main__":
    unittest.main()
