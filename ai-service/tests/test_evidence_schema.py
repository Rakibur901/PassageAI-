from datetime import UTC, datetime
from uuid import uuid4

import pytest
from pydantic import ValidationError

from app.schemas.evidence import ApprovedEvidence, NoEvidenceResult


def test_approved_evidence_requires_reviewed_timezone_aware_reference() -> None:
    data = {
        "snapshot_id": uuid4(),
        "url": "https://example.invalid/source",
        "retrieved_at": datetime.now(UTC),
        "verified_at": datetime.now(UTC),
        "verification_status": "APPROVED",
    }
    assert ApprovedEvidence.model_validate(data).verification_status == "APPROVED"
    with pytest.raises(ValidationError):
        ApprovedEvidence.model_validate({**data, "verification_status": "PENDING"})
    with pytest.raises(ValidationError):
        ApprovedEvidence.model_validate({**data, "verified_at": datetime(2026, 1, 1)})
    with pytest.raises(ValidationError):
        ApprovedEvidence.model_validate({**data, "secret": "not allowed"})


def test_no_evidence_never_contains_an_invented_answer() -> None:
    assert NoEvidenceResult(limitations="No verified snapshot available").citations == ()
    with pytest.raises(ValidationError):
        NoEvidenceResult(limitations="Unknown", answer="Invented claim")
    with pytest.raises(ValidationError):
        NoEvidenceResult(limitations="Unknown", citations=["https://example.invalid"])
