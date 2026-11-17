from __future__ import annotations

import logging
from datetime import UTC, datetime
from uuid import UUID, uuid4

from fastapi import FastAPI, Request
from fastapi.encoders import jsonable_encoder
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel

app = FastAPI(title="PassageAI AI Service", version="0.1.0")
logger = logging.getLogger(__name__)


def request_id_for(request: Request) -> str:
    request_id = getattr(request.state, "request_id", None)
    if request_id is not None:
        return request_id

    incoming_id = request.headers.get("X-Request-Id")
    try:
        return str(UUID(incoming_id)) if incoming_id else str(uuid4())
    except ValueError:
        return str(uuid4())


@app.middleware("http")
async def request_id_middleware(request: Request, call_next):
    request.state.request_id = request_id_for(request)
    response = await call_next(request)
    response.headers["X-Request-Id"] = request.state.request_id
    return response


class HealthResponse(BaseModel):
    status: str
    timestamp: datetime


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(status="ok", timestamp=datetime.now(UTC))


@app.exception_handler(RequestValidationError)
async def validation_error_handler(
    request: Request, exception: RequestValidationError
) -> JSONResponse:
    request_id = request_id_for(request)
    return JSONResponse(
        status_code=422,
        content={
            "code": "VALIDATION_ERROR",
            "message": "Request validation failed",
            "details": jsonable_encoder(exception.errors()),
            "requestId": request_id,
            "timestamp": datetime.now(UTC).isoformat(),
        },
        headers={"X-Request-Id": request_id},
    )


@app.exception_handler(Exception)
async def unexpected_error_handler(request: Request, exception: Exception) -> JSONResponse:
    request_id = request_id_for(request)
    logger.exception("Unhandled request error (requestId=%s)", request_id)
    return JSONResponse(
        status_code=500,
        content={
            "code": "INTERNAL_ERROR",
            "message": "An unexpected error occurred",
            "details": "Contact support with the request ID.",
            "requestId": request_id,
            "timestamp": datetime.now(UTC).isoformat(),
        },
        headers={"X-Request-Id": request_id},
    )
