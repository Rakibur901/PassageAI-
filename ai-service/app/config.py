"""Environment-based settings for the stateless AI service."""

import os
from dataclasses import dataclass
from pathlib import Path

ENV_FILE = Path(__file__).resolve().parent.parent / ".env"


@dataclass(frozen=True)
class Settings:
    ai_api_key: str = ""
    ai_base_url: str = "https://api.openai.com/v1"
    ai_model: str = "gpt-4o-mini"
    ai_timeout_seconds: float = 25.0
    internal_api_key: str = ""

    @property
    def provider_configured(self) -> bool:
        return bool(self.ai_api_key.strip())


def load_env_file(path: Path = ENV_FILE) -> None:
    """Load KEY=value lines from .env; real environment variables win."""
    if not path.is_file():
        return
    for line in path.read_text(encoding="utf-8").splitlines():
        key, separator, value = line.strip().partition("=")
        if separator and not key.startswith("#"):
            os.environ.setdefault(key.strip(), value.strip().strip("\"'"))


def get_settings() -> Settings:
    """Read settings from the environment on each call (easy to override in tests)."""
    return Settings(
        ai_api_key=os.getenv("AI_API_KEY", ""),
        ai_base_url=os.getenv("AI_BASE_URL", "https://api.openai.com/v1").rstrip("/"),
        ai_model=os.getenv("AI_MODEL", "gpt-4o-mini"),
        ai_timeout_seconds=float(os.getenv("AI_TIMEOUT_SECONDS", "25")),
        internal_api_key=os.getenv("AI_INTERNAL_API_KEY", "").strip(),
    )
