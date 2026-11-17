"""Evidence metadata contract for future Spring-to-AI requests (Stage 8)."""

from datetime import datetime
from typing import Literal
from uuid import UUID

from pydantic import AnyHttpUrl, BaseModel, ConfigDict, field_validator


class ApprovedEvidence(BaseModel):
    model_config = ConfigDict(extra="forbid")

    snapshot_id: UUID
    url: AnyHttpUrl
    retrieved_at: datetime
    verified_at: datetime
    verification_status: Literal["APPROVED"]

    @field_validator("retrieved_at", "verified_at")
    @classmethod
    def timezone_required(cls, value: datetime) -> datetime:
        if value.tzinfo is None or value.utcoffset() is None:
            raise ValueError("Evidence timestamps require a timezone")
        return value


class NoEvidenceResult(BaseModel):
    model_config = ConfigDict(extra="forbid")

    grounding_status: Literal["NO_EVIDENCE"] = "NO_EVIDENCE"
    answer: None = None
    citations: tuple[()] = ()
    limitations: str
