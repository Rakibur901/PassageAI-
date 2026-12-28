"""Passage AI Python service: stateless document generation and mock interviews."""

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.llm import LLMError
from app.routers import documents, interview

app = FastAPI(title="Passage AI Service", version="0.1.0")


@app.exception_handler(LLMError)
async def handle_llm_error(request: Request, exc: LLMError) -> JSONResponse:
    return JSONResponse(status_code=exc.status_code, content={"detail": exc.message})


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "ok"}


app.include_router(documents.router)
app.include_router(interview.router)
