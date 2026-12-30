"""Environment-based settings for the stateless AI service.

Supports a zero-cost multi-provider failover chain of OpenAI-compatible APIs:
1. Primary (`AI_API_KEY` / `AI_BASE_URL` / `AI_MODEL`) — e.g. Google AI Studio Gemini
2. Groq (`GROQ_API_KEY`) — free tier, no credit card required
3. OpenRouter (`OPENROUTER_API_KEY`) — free `:free` router, no credit card required
4. Cloudflare Workers AI (`CLOUDFLARE_API_TOKEN` + `CLOUDFLARE_ACCOUNT_ID`) — free daily Neurons
5. Optional custom backup (`BACKUP_AI_API_KEY` / `BACKUP_AI_BASE_URL` / `BACKUP_AI_MODEL`)
"""

import os
from dataclasses import dataclass, field
from pathlib import Path

ENV_FILE = Path(__file__).resolve().parent.parent / ".env"

GROQ_BASE_URL = "https://api.groq.com/openai/v1"
GROQ_DEFAULT_MODEL = "llama-3.3-70b-versatile"

OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1"
OPENROUTER_DEFAULT_MODEL = "openrouter/free"

CLOUDFLARE_DEFAULT_MODEL = "@cf/meta/llama-3.3-70b-instruct-fp8-fast"


@dataclass(frozen=True)
class ProviderConfig:
    name: str
    api_key: str
    base_url: str
    model: str
    extra_headers: dict[str, str] = field(default_factory=dict)


@dataclass(frozen=True)
class Settings:
    ai_api_key: str = ""
    ai_base_url: str = "https://api.openai.com/v1"
    ai_model: str = "gpt-4o-mini"
    ai_timeout_seconds: float = 25.0
    internal_api_key: str = ""
    groq_api_key: str = ""
    groq_model: str = GROQ_DEFAULT_MODEL
    openrouter_api_key: str = ""
    openrouter_model: str = OPENROUTER_DEFAULT_MODEL
    openrouter_referer: str = "https://passageai-one.vercel.app"
    cloudflare_api_token: str = ""
    cloudflare_account_id: str = ""
    cloudflare_model: str = CLOUDFLARE_DEFAULT_MODEL
    backup_ai_api_key: str = ""
    backup_ai_base_url: str = ""
    backup_ai_model: str = ""

    @property
    def providers(self) -> tuple[ProviderConfig, ...]:
        """Ordered list of configured providers used for automatic failover."""
        chain: list[ProviderConfig] = []

        if self.ai_api_key.strip():
            chain.append(
                ProviderConfig(
                    name="primary",
                    api_key=self.ai_api_key.strip(),
                    base_url=self.ai_base_url.rstrip("/"),
                    model=self.ai_model.strip() or "gpt-4o-mini",
                )
            )

        if self.groq_api_key.strip():
            chain.append(
                ProviderConfig(
                    name="groq",
                    api_key=self.groq_api_key.strip(),
                    base_url=GROQ_BASE_URL,
                    model=self.groq_model.strip() or GROQ_DEFAULT_MODEL,
                )
            )

        if self.openrouter_api_key.strip():
            chain.append(
                ProviderConfig(
                    name="openrouter",
                    api_key=self.openrouter_api_key.strip(),
                    base_url=OPENROUTER_BASE_URL,
                    model=self.openrouter_model.strip() or OPENROUTER_DEFAULT_MODEL,
                    extra_headers={
                        "HTTP-Referer": self.openrouter_referer.strip() or "https://passageai-one.vercel.app",
                        "X-Title": "Passage AI",
                    },
                )
            )

        if self.cloudflare_api_token.strip() and self.cloudflare_account_id.strip():
            account_id = self.cloudflare_account_id.strip()
            chain.append(
                ProviderConfig(
                    name="cloudflare",
                    api_key=self.cloudflare_api_token.strip(),
                    base_url=f"https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/v1",
                    model=self.cloudflare_model.strip() or CLOUDFLARE_DEFAULT_MODEL,
                )
            )

        if (
            self.backup_ai_api_key.strip()
            and self.backup_ai_base_url.strip()
            and self.backup_ai_model.strip()
        ):
            chain.append(
                ProviderConfig(
                    name="backup",
                    api_key=self.backup_ai_api_key.strip(),
                    base_url=self.backup_ai_base_url.rstrip("/"),
                    model=self.backup_ai_model.strip(),
                )
            )

        return tuple(chain)

    @property
    def provider_configured(self) -> bool:
        return bool(self.providers)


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
        groq_api_key=os.getenv("GROQ_API_KEY", ""),
        groq_model=os.getenv("GROQ_MODEL", GROQ_DEFAULT_MODEL),
        openrouter_api_key=os.getenv("OPENROUTER_API_KEY", ""),
        openrouter_model=os.getenv("OPENROUTER_MODEL", OPENROUTER_DEFAULT_MODEL),
        openrouter_referer=os.getenv("OPENROUTER_REFERER", "https://passageai-one.vercel.app"),
        cloudflare_api_token=os.getenv("CLOUDFLARE_API_TOKEN", ""),
        cloudflare_account_id=os.getenv("CLOUDFLARE_ACCOUNT_ID", ""),
        cloudflare_model=os.getenv("CLOUDFLARE_MODEL", CLOUDFLARE_DEFAULT_MODEL),
        backup_ai_api_key=os.getenv("BACKUP_AI_API_KEY", ""),
        backup_ai_base_url=os.getenv("BACKUP_AI_BASE_URL", ""),
        backup_ai_model=os.getenv("BACKUP_AI_MODEL", ""),
    )
