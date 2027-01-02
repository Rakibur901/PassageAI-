"""Lightweight Retrieval-Augmented Generation (RAG) module ($0, no heavy ML deps).

Uses Google AI Studio free embeddings (text-embedding-004 / gemini-embedding-001)
when a Gemini API key is configured, and gracefully falls back to deterministic
lexical scoring so official-source citations always work offline and in tests.

Designed to stay well inside Render's 512 MB Free tier (pure httpx + math).
"""

from dataclasses import dataclass
import math
import os
import re
from typing import Optional

import httpx

from app.knowledge import COUNTRY_GUIDANCE, get_country_guidance

_TOKEN_RE = re.compile(r"[a-z0-9]+")
_STOPWORDS = frozenset({
    "the", "and", "for", "with", "that", "this", "from", "are", "was",
    "have", "has", "not", "but", "you", "your", "can", "will", "what",
    "how", "why", "when", "where", "which", "about", "into", "over",
    "should", "would", "could", "need", "must", "does", "did", "all",
})

GEMINI_EMBED_URL = (
    "https://generativelanguage.googleapis.com/v1beta/models/"
    "text-embedding-004:embedContent"
)


@dataclass(frozen=True)
class KnowledgeChunk:
    id: str
    country: str
    category: str
    title: str
    authority: str
    url: str
    snippet: str


@dataclass(frozen=True)
class RetrievedCitation:
    id: str
    country: str
    title: str
    authority: str
    url: str
    snippet: str
    score: float
    method: str

    def to_dict(self) -> dict[str, object]:
        return {
            "id": self.id,
            "country": self.country,
            "title": self.title,
            "authority": self.authority,
            "url": self.url,
            "snippet": self.snippet,
            "score": round(self.score, 3),
            "method": self.method,
        }


def build_knowledge_chunks() -> tuple[KnowledgeChunk, ...]:
    """Flatten curated official government & scholarship guidance into citable chunks."""
    chunks: list[KnowledgeChunk] = []
    for item in COUNTRY_GUIDANCE:
        slug = re.sub(r"[^a-z0-9]+", "-", item.country.lower()).strip("-")
        focus_text = "; ".join(item.interview_focus)
        chunks.append(
            KnowledgeChunk(
                id=f"{slug}-visa",
                country=item.country,
                category="VISA",
                title=f"{item.country} — {item.visa_name}",
                authority=item.authority,
                url=item.portal_url,
                snippet=(
                    f"Official visa route: {item.visa_name} administered by {item.authority}. "
                    f"Key evaluation criteria: {focus_text}."
                ),
            )
        )
        chunks.append(
            KnowledgeChunk(
                id=f"{slug}-scholarship",
                country=item.country,
                category="SCHOLARSHIP_ESSAY",
                title=f"{item.country} — {item.scholarship_portal_name}",
                authority=item.scholarship_portal_name,
                url=item.scholarship_portal_url,
                snippet=(
                    f"Admissions writing convention for {item.country}: {item.essay_style} "
                    f"Official funding directory: {item.scholarship_portal_name}."
                ),
            )
        )
    return tuple(chunks)


_ALL_CHUNKS = build_knowledge_chunks()
_EMBEDDING_CACHE: dict[str, list[float]] = {}


def _tokenize(text: str) -> list[str]:
    return [tok for tok in _TOKEN_RE.findall(text.lower()) if len(tok) > 1 and tok not in _STOPWORDS]


def _lexical_score(query_tokens: list[str], chunk: KnowledgeChunk, preferred_country: Optional[str]) -> float:
    if not query_tokens:
        base = 0.25
    else:
        haystack = _tokenize(f"{chunk.country} {chunk.title} {chunk.authority} {chunk.snippet} {chunk.category}")
        if not haystack:
            return 0.0
        counts: dict[str, int] = {}
        for tok in haystack:
            counts[tok] = counts.get(tok, 0) + 1
        hits = 0.0
        for q in query_tokens:
            if q in counts:
                hits += 1.0 + min(counts[q] - 1, 2) * 0.25
            elif any(h.startswith(q) or q.startswith(h) for h in counts if len(h) >= 4):
                hits += 0.5
        base = hits / max(len(query_tokens), 1)

    if preferred_country:
        resolved = get_country_guidance(preferred_country)
        target_name = resolved.country.lower() if resolved else preferred_country.strip().lower()
        if chunk.country.lower() == target_name:
            base += 0.75
    return min(1.0, base)


def cosine_similarity(vec_a: list[float], vec_b: list[float]) -> float:
    if not vec_a or not vec_b or len(vec_a) != len(vec_b):
        return 0.0
    dot = sum(a * b for a, b in zip(vec_a, vec_b))
    norm_a = math.sqrt(sum(a * a for a in vec_a))
    norm_b = math.sqrt(sum(b * b for b in vec_b))
    if norm_a == 0.0 or norm_b == 0.0:
        return 0.0
    return dot / (norm_a * norm_b)


def _gemini_embed_key() -> str:
    explicit = os.getenv("GEMINI_API_KEY", "").strip()
    if explicit:
        return explicit
    base_url = os.getenv("AI_BASE_URL", "")
    ai_key = os.getenv("AI_API_KEY", "").strip()
    if ai_key and "generativelanguage.googleapis.com" in base_url:
        return ai_key
    return ""


async def embed_text(text: str) -> Optional[list[float]]:
    """Fetch a 768-dim embedding from Google AI Studio free tier if configured."""
    api_key = _gemini_embed_key()
    if not api_key or not text.strip():
        return None
    cache_key = text.strip()[:400]
    if cache_key in _EMBEDDING_CACHE:
        return _EMBEDDING_CACHE[cache_key]

    try:
        async with httpx.AsyncClient(timeout=8.0) as client:
            resp = await client.post(
                f"{GEMINI_EMBED_URL}?key={api_key}",
                json={
                    "model": "models/text-embedding-004",
                    "content": {"parts": [{"text": text[:2000]}]},
                    "outputDimensionality": 768,
                },
            )
        if resp.status_code != 200:
            return None
        values = resp.json().get("embedding", {}).get("values")
        if isinstance(values, list) and len(values) > 0:
            floats = [float(v) for v in values]
            if len(_EMBEDDING_CACHE) < 128:
                _EMBEDDING_CACHE[cache_key] = floats
            return floats
    except (httpx.HTTPError, ValueError, TypeError, KeyError):
        return None
    return None


def retrieve_citations_sync(
    query: str,
    *,
    country: Optional[str] = None,
    category: Optional[str] = None,
    top_k: int = 3,
) -> list[RetrievedCitation]:
    """Deterministic lexical RAG retriever (zero latency, works offline/in tests)."""
    tokens = _tokenize(query)
    scored: list[RetrievedCitation] = []
    for chunk in _ALL_CHUNKS:
        if category and chunk.category != category:
            continue
        score = _lexical_score(tokens, chunk, country)
        if score > 0.05:
            scored.append(
                RetrievedCitation(
                    id=chunk.id,
                    country=chunk.country,
                    title=chunk.title,
                    authority=chunk.authority,
                    url=chunk.url,
                    snippet=chunk.snippet,
                    score=score,
                    method="lexical",
                )
            )
    scored.sort(key=lambda c: c.score, reverse=True)
    return scored[: max(1, top_k)]


async def retrieve_citations(
    query: str,
    *,
    country: Optional[str] = None,
    category: Optional[str] = None,
    top_k: int = 3,
) -> list[RetrievedCitation]:
    """Hybrid RAG retrieval: Gemini embeddings when key exists, else lexical."""
    lexical = retrieve_citations_sync(query, country=country, category=category, top_k=max(top_k, 5))
    query_vec = await embed_text(f"{country or ''} {query}".strip())
    if query_vec is None:
        return lexical[: max(1, top_k)]

    reranked: list[RetrievedCitation] = []
    for cand in lexical:
        chunk_vec = await embed_text(f"{cand.title}. {cand.snippet}")
        if chunk_vec is not None:
            vec_score = max(0.0, cosine_similarity(query_vec, chunk_vec))
            blended = 0.65 * vec_score + 0.35 * cand.score
            reranked.append(
                RetrievedCitation(
                    id=cand.id,
                    country=cand.country,
                    title=cand.title,
                    authority=cand.authority,
                    url=cand.url,
                    snippet=cand.snippet,
                    score=blended,
                    method="vector",
                )
            )
        else:
            reranked.append(cand)

    reranked.sort(key=lambda c: c.score, reverse=True)
    return reranked[: max(1, top_k)]


def format_citations_context(citations: list[RetrievedCitation]) -> str:
    if not citations:
        return ""
    lines = ["Retrieved official source snippets (cite by title/URL where helpful; never invent fees or policy dates):"]
    for idx, cit in enumerate(citations, start=1):
        lines.append(f"[{idx}] {cit.title} ({cit.url}): {cit.snippet}")
    return "\n".join(lines)
