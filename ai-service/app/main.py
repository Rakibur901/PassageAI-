"""Passage AI Python service: stateless document generation and mock interviews."""

from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.config import load_env_file
from app.llm import LLMError
from app.routers import documents, interview


@asynccontextmanager
async def lifespan(_: FastAPI) -> AsyncIterator[None]:
    # On startup, not on import, so the tests never pick up a real provider key.
    load_env_file()
    yield


app = FastAPI(title="Passage AI Service", version="0.1.0", lifespan=lifespan)


@app.exception_handler(LLMError)
async def handle_llm_error(request: Request, exc: LLMError) -> JSONResponse:
    return JSONResponse(status_code=exc.status_code, content={"detail": exc.message})


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


app.include_router(documents.router)
app.include_router(interview.router)
