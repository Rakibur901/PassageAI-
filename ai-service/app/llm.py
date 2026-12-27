"""Shared provider client. The API key lives only in this service's environment."""

import httpx

from app.config import get_settings


class LLMError(Exception):
    """Clear failure from the provider, mapped to an HTTP error by main.py."""

    def __init__(self, message: str, status_code: int = 502) -> None:
        super().__init__(message)
        self.message = message
        self.status_code = status_code


async def chat_completion(system_prompt: str, user_prompt: str) -> str:
    """Call an OpenAI-compatible chat completions endpoint and return the text."""
    settings = get_settings()
    if not settings.provider_configured:
        raise LLMError("The AI provider is not configured.", status_code=503)

    payload = {
        "model": settings.ai_model,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt},
        ],
        "temperature": 0.4,
    }
    headers = {
        "Authorization": f"Bearer {settings.ai_api_key}",
        "Content-Type": "application/json",
    }

    try:
        async with httpx.AsyncClient(timeout=settings.ai_timeout_seconds) as client:
            response = await client.post(
                f"{settings.ai_base_url}/chat/completions",
                headers=headers,
                json=payload,
            )
    except httpx.TimeoutException as exc:
        raise LLMError("The AI provider timed out.", status_code=504) from exc
    except httpx.HTTPError as exc:
        raise LLMError("The AI provider could not be reached.", status_code=502) from exc

    if response.status_code >= 400:
        raise LLMError("The AI provider rejected the request.", status_code=502)

    try:
        content = response.json()["choices"][0]["message"]["content"]
    except (ValueError, KeyError, IndexError, TypeError) as exc:
        raise LLMError(
            "The AI provider returned an unexpected response.", status_code=502
        ) from exc

    text = content.strip() if isinstance(content, str) else ""
    if not text:
        raise LLMError("The AI provider returned an empty response.", status_code=502)
    return text
