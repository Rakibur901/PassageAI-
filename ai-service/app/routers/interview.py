"""Mock interview routes (F15). Implemented by the F15 feature branch."""

from fastapi import APIRouter

router = APIRouter(prefix="/ai/interview", tags=["interview"])
