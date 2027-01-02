"""Passage AI Python service: stateless document generation and mock interviews."""

from collections.abc import AsyncIterator, Awaitable, Callable
from contextlib import asynccontextmanager
import hmac

from fastapi import FastAPI, Request, Response
from fastapi.responses import JSONResponse

from app.config import get_settings, load_env_file
from app.knowledge import list_sources_payload
from app.llm import LLMError
from app.routers import documents, interview, rag


@asynccontextmanager
async def lifespan(_: FastAPI) -> AsyncIterator[None]:
    # On startup, not on import, so the tests never pick up a real provider key.
    load_env_file()
    yield


app = FastAPI(title="Passage AI Service", version="0.1.0", lifespan=lifespan)


@app.middleware("http")
async def require_internal_api_key(
    request: Request, call_next: Callable[[Request], Awaitable[Response]]
) -> Response:
    expected = get_settings().internal_api_key
    if expected and request.url.path.startswith("/ai/"):
        provided = request.headers.get("X-Internal-Api-Key", "")
        if not hmac.compare_digest(provided, expected):
            return JSONResponse(status_code=401, content={"detail": "Unauthorized"})
    return await call_next(request)


@app.exception_handler(LLMError)
async def handle_llm_error(request: Request, exc: LLMError) -> JSONResponse:
    return JSONResponse(status_code=exc.status_code, content={"detail": exc.message})


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


@app.get("/ai/sources")
def ai_sources() -> dict[str, object]:
    """Return active provider metadata (no keys) and curated free/official sources."""
    settings = get_settings()
    return {
        "configuredProviders": [
            {"name": p.name, "model": p.model} for p in settings.providers
        ],
        **list_sources_payload(),
    }


app.include_router(documents.router)
app.include_router(interview.router)
app.include_router(rag.router)
