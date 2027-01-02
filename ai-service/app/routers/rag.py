"""Grounded RAG Q&A endpoint returning official government/scholarship citations."""

from typing import Optional

from fastapi import APIRouter
from pydantic import BaseModel, Field

from app.config import get_settings
from app.llm import chat_completion
from app.rag import format_citations_context, retrieve_citations

router = APIRouter(prefix="/ai/rag", tags=["rag"])

RAG_SYSTEM_PROMPT = (
    "You are Passage AI's grounded study-abroad assistant. Answer clearly and concisely "
    "(3-6 sentences) using ONLY the official source snippets supplied. Cite sources inline "
    "like [1] or [2]. Never invent exact visa fees, processing times, or deadline dates — "
    "tell the student to verify live figures on the linked official portal."
)


class RagQueryRequest(BaseModel):
    question: str = Field(..., min_length=5, max_length=600)
    country: Optional[str] = Field(default=None, max_length=80)
    topK: int = Field(default=3, ge=1, le=5)


class CitationPayload(BaseModel):
    id: str
    country: str
    title: str
    authority: str
    url: str
    snippet: str
    score: float
    method: str


class RagQueryResponse(BaseModel):
    answer: str
    citations: list[CitationPayload]
    retrievalMethod: str


@router.post("/query", response_model=RagQueryResponse)
async def rag_query(request: RagQueryRequest) -> RagQueryResponse:
    citations = await retrieve_citations(
        request.question,
        country=request.country,
        top_k=request.topK,
    )
    method = "vector" if any(c.method == "vector" for c in citations) else "lexical"

    if get_settings().provider_configured and citations:
        context_block = format_citations_context(citations)
        user_prompt = f"Question: {request.question.strip()}\n\n{context_block}"
        answer = await chat_completion(
            RAG_SYSTEM_PROMPT,
            user_prompt,
            temperature=0.2,
        )
    elif citations:
        top = citations[0]
        answer = (
            f"Based on {top.title} ({top.authority}) [1]: {top.snippet} "
            f"Always confirm live fees and deadlines directly on the official portal."
        )
    else:
        answer = (
            "I could not find a matching official source snippet for that question. "
            "Try naming your target country (for example Germany, UK, Canada, USA, or Australia)."
        )

    return RagQueryResponse(
        answer=answer.strip(),
        citations=[CitationPayload(**c.to_dict()) for c in citations],
        retrievalMethod=method,
    )
