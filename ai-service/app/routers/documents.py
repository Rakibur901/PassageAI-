"""Document generation routes (F11). Implemented by the F11 feature branch."""

from fastapi import APIRouter

router = APIRouter(prefix="/ai/documents", tags=["documents"])
