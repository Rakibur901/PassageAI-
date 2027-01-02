"""Shared multi-provider client with automatic free-tier failover.

API keys and user payloads are never logged.
"""

from collections.abc import AsyncIterator
import json
import logging

import httpx

from app.config import ProviderConfig, get_settings

logger = logging.getLogger(__name__)


class LLMError(Exception):
    """Clear failure from the provider chain, mapped to an HTTP error by main.py."""

    def __init__(self, message: str, status_code: int = 502) -> None:
        super().__init__(message)
        self.message = message
        self.status_code = status_code


async def _call_provider(
    client: httpx.AsyncClient,
    provider: ProviderConfig,
    system_prompt: str,
    user_prompt: str,
    *,
    temperature: float,
    json_mode: bool,
) -> str:
    payload: dict[str, object] = {
        "model": provider.model,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt},
        ],
        "temperature": temperature,
    }
    if json_mode:
        payload["response_format"] = {"type": "json_object"}

    headers = {
        "Authorization": f"Bearer {provider.api_key}",
        "Content-Type": "application/json",
        **provider.extra_headers,
    }

    endpoint = f"{provider.base_url}/chat/completions"
    try:
        response = await client.post(endpoint, headers=headers, json=payload)
        # Some free-tier models reject `response_format`; retry once without it.
        if json_mode and response.status_code == 400:
            retry_payload = {k: v for k, v in payload.items() if k != "response_format"}
            response = await client.post(endpoint, headers=headers, json=retry_payload)
    except httpx.TimeoutException as exc:
        raise LLMError("The AI provider timed out.", status_code=504) from exc
    except httpx.HTTPError as exc:
        raise LLMError("The AI provider could not be reached.", status_code=502) from exc

    if response.status_code == 429:
        raise LLMError("The AI provider rate limit was reached.", status_code=429)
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


async def chat_completion(
    system_prompt: str,
    user_prompt: str,
    *,
    temperature: float = 0.4,
    json_mode: bool = False,
) -> str:
    """Call configured OpenAI-compatible providers in order until one succeeds."""
    settings = get_settings()
    providers = settings.providers
    if not providers:
        raise LLMError("The AI provider is not configured.", status_code=503)

    per_provider_timeout = settings.ai_timeout_seconds
    if len(providers) > 1:
        # Bound each provider attempt so failover finishes before the backend read timeout.
        per_provider_timeout = min(settings.ai_timeout_seconds, 15.0)

    last_error: LLMError | None = None
    async with httpx.AsyncClient(timeout=per_provider_timeout) as client:
        for provider in providers:
            try:
                return await _call_provider(
                    client,
                    provider,
                    system_prompt,
                    user_prompt,
                    temperature=temperature,
                    json_mode=json_mode,
                )
            except LLMError as exc:
                last_error = exc
                logger.warning(
                    "AI provider '%s' (%s) failed with status %d; trying next fallback if available.",
                    provider.name,
                    provider.model,
                    exc.status_code,
                )

    assert last_error is not None
    raise last_error


async def _stream_provider(
    client: httpx.AsyncClient,
    provider: ProviderConfig,
    system_prompt: str,
    user_prompt: str,
    *,
    temperature: float,
) -> AsyncIterator[str]:
    payload: dict[str, object] = {
        "model": provider.model,
        "messages": [
            {"role": "system", "content": system_prompt},
            {"role": "user", "content": user_prompt},
        ],
        "temperature": temperature,
        "stream": True,
    }
    headers = {
        "Authorization": f"Bearer {provider.api_key}",
        "Content-Type": "application/json",
        **provider.extra_headers,
    }
    endpoint = f"{provider.base_url}/chat/completions"

    try:
        async with client.stream("POST", endpoint, headers=headers, json=payload) as response:
            if response.status_code == 429:
                raise LLMError("The AI provider rate limit was reached.", status_code=429)
            if response.status_code >= 400:
                raise LLMError("The AI provider rejected the streaming request.", status_code=502)

            async for raw_line in response.aiter_lines():
                line = raw_line.strip()
                if not line or not line.startswith("data:"):
                    continue
                data_part = line[5:].strip()
                if data_part == "[DONE]":
                    break
                try:
                    event = json.loads(data_part)
                    delta = event["choices"][0].get("delta", {}).get("content")
                except (ValueError, KeyError, IndexError, TypeError, AttributeError):
                    continue
                if isinstance(delta, str) and delta:
                    yield delta
    except httpx.TimeoutException as exc:
        raise LLMError("The AI provider timed out.", status_code=504) from exc
    except httpx.HTTPError as exc:
        raise LLMError("The AI provider could not be reached.", status_code=502) from exc


async def stream_chat_completion(
    system_prompt: str,
    user_prompt: str,
    *,
    temperature: float = 0.35,
) -> AsyncIterator[str]:
    """Stream tokens from configured providers, failing over before the first chunk."""
    settings = get_settings()
    providers = settings.providers
    if not providers:
        raise LLMError("The AI provider is not configured.", status_code=503)

    per_provider_timeout = settings.ai_timeout_seconds
    if len(providers) > 1:
        per_provider_timeout = min(settings.ai_timeout_seconds, 20.0)

    last_error: LLMError | None = None
    async with httpx.AsyncClient(timeout=per_provider_timeout) as client:
        for provider in providers:
            emitted = False
            try:
                async for chunk in _stream_provider(
                    client,
                    provider,
                    system_prompt,
                    user_prompt,
                    temperature=temperature,
                ):
                    emitted = True
                    yield chunk
                if emitted:
                    return
                raise LLMError("The AI provider returned an empty stream.", status_code=502)
            except LLMError as exc:
                last_error = exc
                if emitted:
                    raise
                logger.warning(
                    "Streaming provider '%s' (%s) failed with status %d; trying next fallback.",
                    provider.name,
                    provider.model,
                    exc.status_code,
                )

    assert last_error is not None
    raise last_error
