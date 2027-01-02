"""Document generation routes (F11) plus AI SOP/Essay reviewer."""

from datetime import date
import json
import re
from typing import Literal, Optional

from fastapi import APIRouter
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field

from app.config import get_settings
from app.knowledge import format_essay_grounding
from app.llm import LLMError, chat_completion, stream_chat_completion
from app.rag import format_citations_context, retrieve_citations

router = APIRouter(prefix="/ai/documents", tags=["documents"])

DocumentType = Literal["SOP", "COVER_LETTER", "MOTIVATION_LETTER", "OTHER"]
LanguageTestType = Literal["IELTS", "TOEFL", "PTE", "DUOLINGO", "OTHER"]

SYSTEM_PROMPT = (
    "You are an expert study-abroad application writer. Write a complete, "
    "polished document for the applicant using only the facts provided. "
    "Use plain text only: no markdown fences, no headings with #, no bullet "
    "markers, and no placeholders. Never invent qualifications, scores, "
    "awards, or experiences that are not in the provided details. Return only "
    "the final document text."
)

REVIEW_SYSTEM_PROMPT = (
    "You are a strict, constructive graduate admissions reviewer. Evaluate the "
    "applicant's essay draft and return ONLY valid JSON with this exact shape: "
    '{"overallScore": <int 0-100>, "clarityScore": <int 0-100>, '
    '"structureScore": <int 0-100>, "fitScore": <int 0-100>, '
    '"summary": "<1-2 concise sentences>", '
    '"strengths": ["<specific strength>", ...], '
    '"improvements": ["<specific actionable fix>", ...]}. '
    "Give 2-4 strengths and 3-5 concrete improvements. Do not use markdown or code fences."
)

CV_REVIEW_SYSTEM_PROMPT = (
    "You are a strict academic CV and graduate admissions reviewer. Evaluate the "
    "applicant's pasted CV/resume text across ATS clarity (clarityScore), "
    "formatting & scannability (structureScore), and quantified academic/research fit "
    "(fitScore). Return ONLY valid JSON with this exact shape: "
    '{"overallScore": <int 0-100>, "clarityScore": <int 0-100>, '
    '"structureScore": <int 0-100>, "fitScore": <int 0-100>, '
    '"summary": "<1-2 concise sentences>", '
    '"strengths": ["<specific strength>", ...], '
    '"improvements": ["<specific actionable fix>", ...]}. '
    "Give 2-4 strengths and 3-5 concrete improvements. Do not use markdown or code fences."
)

COLD_EMAIL_SYSTEM_PROMPT = (
    "You are an expert graduate admissions mentor helping a student write a concise, "
    "respectful cold email (150-210 words) to a prospective professor or lab PI. "
    "Return ONLY valid JSON with this exact shape: "
    '{"subject": "<crisp professional subject line>", "body": "<plain-text email body>"}. '
    "Use ONLY the facts provided. Never invent published papers, grants, GPA, or skills "
    "that were not given. Avoid flattery clichés; connect the student's concrete work "
    "directly to the professor's research topic. Do not use markdown or code fences."
)


class Education(BaseModel):
    institution: str
    degreeLevel: str
    fieldOfStudy: str
    country: Optional[str] = None
    startDate: date
    endDate: Optional[date] = None
    gpa: Optional[float] = None
    gradingScale: Optional[float] = None


class WorkExperience(BaseModel):
    employer: str
    jobTitle: str
    startDate: date
    endDate: Optional[date] = None
    current: bool = False
    description: Optional[str] = None


class LanguageTest(BaseModel):
    testType: LanguageTestType
    overallScore: float
    testDate: date
    expiryDate: Optional[date] = None


class StandardizedTest(BaseModel):
    testType: str
    totalScore: float
    verbalScore: Optional[float] = None
    quantScore: Optional[float] = None
    writingScore: Optional[float] = None
    testDate: date


class ProfileData(BaseModel):
    fullName: Optional[str] = None
    nationality: Optional[str] = None
    countryOfResidence: Optional[str] = None
    targetCountry: Optional[str] = None
    targetDegreeLevel: Optional[str] = None
    targetField: Optional[str] = None
    intendedIntake: Optional[str] = None
    educations: list[Education] = Field(default_factory=list)
    workExperiences: list[WorkExperience] = Field(default_factory=list)
    languageTests: list[LanguageTest] = Field(default_factory=list)
    standardizedTests: list[StandardizedTest] = Field(default_factory=list)


class ApplicationInfo(BaseModel):
    universityName: Optional[str] = None
    programName: Optional[str] = None
    country: Optional[str] = None
    targetIntake: Optional[str] = None


class DocumentGenerateRequest(BaseModel):
    documentType: DocumentType
    profile: ProfileData
    application: Optional[ApplicationInfo] = None
    extraNotes: Optional[str] = None


class DocumentGenerateResponse(BaseModel):
    content: str


class DocumentReviewRequest(BaseModel):
    documentType: DocumentType = "SOP"
    reviewMode: Literal["ESSAY", "CV"] = "ESSAY"
    content: str = Field(..., min_length=40, max_length=20000)
    targetUniversity: Optional[str] = None
    targetProgram: Optional[str] = None


class ColdEmailRequest(BaseModel):
    professorName: str = Field(..., min_length=2, max_length=120)
    universityName: str = Field(..., min_length=2, max_length=180)
    programName: Optional[str] = Field(default=None, max_length=180)
    researchTopic: str = Field(..., min_length=5, max_length=400)
    paperOrLab: Optional[str] = Field(default=None, max_length=300)
    applicantName: Optional[str] = Field(default=None, max_length=120)
    applicantSummary: str = Field(..., min_length=15, max_length=1500)
    intendedIntake: Optional[str] = Field(default=None, max_length=60)
    country: Optional[str] = Field(default=None, max_length=80)


class ColdEmailResponse(BaseModel):
    subject: str
    body: str


class DocumentReviewResponse(BaseModel):
    overallScore: int
    clarityScore: int
    structureScore: int
    fitScore: int
    wordCount: int
    summary: str
    strengths: list[str]
    improvements: list[str]


@router.post("/generate", response_model=DocumentGenerateResponse)
async def generate_document(
    request: DocumentGenerateRequest,
) -> DocumentGenerateResponse:
    if get_settings().provider_configured:
        content = await chat_completion(
            SYSTEM_PROMPT,
            _build_user_prompt(request),
            temperature=0.35,
        )
        text = content.strip() if isinstance(content, str) else ""
        if not text:
            raise LLMError("The AI provider returned an empty document.", status_code=502)
        return DocumentGenerateResponse(content=text)
    return DocumentGenerateResponse(content=_fallback_document(request))


def _sse_event(event: str, data: object) -> str:
    return f"event: {event}\ndata: {json.dumps(data, ensure_ascii=False)}\n\n"


@router.post("/generate/stream")
async def generate_document_stream(request: DocumentGenerateRequest) -> StreamingResponse:
    """Stream document draft token-by-token via Server-Sent Events with RAG citations."""
    target_country = (
        request.application.country
        if request.application and request.application.country
        else request.profile.targetCountry
    )
    query = (
        f"{_document_label(request.documentType)} {target_country or ''} "
        f"{request.profile.targetField or ''} {request.application.programName if request.application else ''}"
    ).strip()

    async def event_stream():
        citations = await retrieve_citations(query, country=target_country, top_k=3)
        citation_dicts = [c.to_dict() for c in citations]
        yield _sse_event("citations", citation_dicts)

        parts: list[str] = []
        if get_settings().provider_configured:
            user_prompt = _build_user_prompt(request)
            rag_context = format_citations_context(citations)
            if rag_context:
                user_prompt = f"{user_prompt}\n\n{rag_context}"
            try:
                async for chunk in stream_chat_completion(
                    SYSTEM_PROMPT,
                    user_prompt,
                    temperature=0.35,
                ):
                    parts.append(chunk)
                    yield _sse_event("delta", {"text": chunk})
            except LLMError as exc:
                if not parts:
                    yield _sse_event("error", {"detail": exc.message, "status": exc.status_code})
                    return
        else:
            fallback = _fallback_document(request)
            words = fallback.split(" ")
            step = 8
            for i in range(0, len(words), step):
                chunk = " ".join(words[i : i + step])
                if i + step < len(words):
                    chunk += " "
                parts.append(chunk)
                yield _sse_event("delta", {"text": chunk})

        full_text = "".join(parts).strip()
        yield _sse_event("done", {"content": full_text, "citations": citation_dicts})

    return StreamingResponse(
        event_stream(),
        media_type="text/event-stream",
        headers={
            "Cache-Control": "no-cache",
            "X-Accel-Buffering": "no",
        },
    )


@router.post("/review", response_model=DocumentReviewResponse)
async def review_document(
    request: DocumentReviewRequest,
) -> DocumentReviewResponse:
    text = request.content.strip()
    word_count = len(re.findall(r"\S+", text))
    if word_count < 10:
        raise LLMError("Draft is too short to review meaningfully.", status_code=422)

    if get_settings().provider_configured:
        target_parts = [
            p for p in (_clean(request.targetProgram), _clean(request.targetUniversity)) if p
        ]
        target_line = " for ".join(target_parts) if target_parts else "an international program"
        is_cv = request.reviewMode == "CV"
        system_prompt = CV_REVIEW_SYSTEM_PROMPT if is_cv else REVIEW_SYSTEM_PROMPT
        doc_label = "Academic CV / Resume" if is_cv else _document_label(request.documentType)
        user_prompt = (
            f"Document type: {doc_label}\n"
            f"Target: {target_line}\n"
            f"Word count: {word_count}\n"
            f"{format_essay_grounding(None)}\n\n"
            f"Draft:\n{text}"
        )
        raw = await chat_completion(
            system_prompt,
            user_prompt,
            temperature=0.15,
            json_mode=True,
        )
        return _parse_review_json(raw, word_count)

    if request.reviewMode == "CV":
        return _heuristic_cv_review(request, text, word_count)
    return _heuristic_review(request, text, word_count)


@router.post("/cold-email", response_model=ColdEmailResponse)
async def generate_cold_email(request: ColdEmailRequest) -> ColdEmailResponse:
    if get_settings().provider_configured:
        lines = [
            f"Professor: {request.professorName.strip()}",
            f"University: {request.universityName.strip()}",
            f"Program: {_clean(request.programName) or 'Graduate / Research program'}",
            f"Research topic / shared interest: {request.researchTopic.strip()}",
            f"Specific lab or paper (optional): {_clean(request.paperOrLab) or 'Not provided'}",
            f"Target intake: {_clean(request.intendedIntake) or 'Upcoming intake'}",
            f"Applicant name: {_clean(request.applicantName) or 'Applicant'}",
            f"Applicant background facts: {request.applicantSummary.strip()}",
            "",
            format_essay_grounding(request.country),
            "",
            "Return JSON with subject and body only.",
        ]
        raw = await chat_completion(
            COLD_EMAIL_SYSTEM_PROMPT,
            "\n".join(lines),
            temperature=0.35,
            json_mode=True,
        )
        return _parse_cold_email_json(raw, request)

    return _fallback_cold_email(request)


def _clamp_score(value: object, default: int = 70) -> int:
    try:
        return max(0, min(100, int(round(float(value)))))
    except (TypeError, ValueError):
        return default


def _parse_review_json(raw: str, word_count: int) -> DocumentReviewResponse:
    cleaned = raw.strip()
    if cleaned.startswith("```"):
        cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
        cleaned = re.sub(r"\s*```$", "", cleaned)
    try:
        data = json.loads(cleaned)
    except json.JSONDecodeError:
        match = re.search(r"\{.*\}", cleaned, re.DOTALL)
        if not match:
            raise LLMError("The AI provider returned malformed review JSON.", status_code=502)
        try:
            data = json.loads(match.group(0))
        except json.JSONDecodeError as exc:
            raise LLMError("The AI provider returned malformed review JSON.", status_code=502) from exc

    strengths = [str(s).strip() for s in (data.get("strengths") or []) if str(s).strip()][:5]
    improvements = [str(s).strip() for s in (data.get("improvements") or []) if str(s).strip()][:6]
    summary = str(data.get("summary") or "").strip()
    if not summary:
        summary = "Your draft has been evaluated across clarity, structure, and program fit."

    return DocumentReviewResponse(
        overallScore=_clamp_score(data.get("overallScore")),
        clarityScore=_clamp_score(data.get("clarityScore")),
        structureScore=_clamp_score(data.get("structureScore")),
        fitScore=_clamp_score(data.get("fitScore")),
        wordCount=word_count,
        summary=summary,
        strengths=strengths or ["Clear effort to explain your motivation."],
        improvements=improvements or ["Add one concrete measurable achievement."],
    )


_CLICHES = (
    "since childhood",
    "passionate about",
    "dream come true",
    "prestigious university",
    "ever since i was",
    "always dreamed",
)


def _heuristic_review(
    request: DocumentReviewRequest, text: str, word_count: int
) -> DocumentReviewResponse:
    lower = text.lower()
    paragraphs = [p.strip() for p in re.split(r"\n\s*\n", text) if p.strip()]
    sentences = [s.strip() for s in re.split(r"[.!?]+", text) if s.strip()]
    avg_sentence = word_count / max(1, len(sentences))
    has_numbers = bool(re.search(r"\d", text))
    found_cliches = [c for c in _CLICHES if c in lower]

    strengths: list[str] = []
    improvements: list[str] = []

    # Structure score
    structure = 58
    if len(paragraphs) >= 3:
        structure += 22
        strengths.append(f"Organized into {len(paragraphs)} distinct paragraphs.")
    else:
        improvements.append("Break your essay into 4–5 focused paragraphs (opening, background, fit, goals, closing).")
    if 350 <= word_count <= 950:
        structure += 16
        strengths.append(f"Strong target length ({word_count} words).")
    elif word_count < 350:
        structure += 5
        improvements.append(f"Expand your draft (currently {word_count} words; most SOPs work best around 500–850 words).")
    else:
        structure += 8
        improvements.append(f"Tighten your draft (currently {word_count} words) to stay crisp and respect portal limits.")

    # Clarity score
    clarity = 66
    if 12 <= avg_sentence <= 24:
        clarity += 18
        strengths.append("Readable sentence rhythm and clear pacing.")
    elif avg_sentence > 28:
        clarity -= 6
        improvements.append("Shorten long sentences so admissions reviewers can scan key claims quickly.")
    if has_numbers:
        clarity += 12
        strengths.append("Includes concrete numbers or metrics that add credibility.")
    else:
        improvements.append("Add specific numbers (GPA, project impact, team size, years of experience) instead of general claims.")
    if found_cliches:
        clarity -= min(18, len(found_cliches) * 6)
        improvements.append(
            f"Replace cliché phrasing ({', '.join(found_cliches[:2])}) with a concrete moment or project."
        )

    # Fit score
    fit = 55
    uni = _clean(request.targetUniversity)
    prog = _clean(request.targetProgram)
    if uni and uni.lower() in lower:
        fit += 22
        strengths.append(f"Explicitly references {uni}.")
    elif uni:
        improvements.append(f"Mention {uni} directly and explain why its faculty, labs, or curriculum fit you.")
    else:
        fit += 10
        improvements.append("Name specific faculty, courses, or research labs at your target university.")

    if prog and prog.lower() in lower:
        fit += 20
        strengths.append(f"Connects directly to {prog}.")
    elif prog:
        improvements.append(f"Tie your background specifically to {prog}.")
    else:
        fit += 8

    clarity = _clamp_score(clarity)
    structure = _clamp_score(structure)
    fit = _clamp_score(fit)
    overall = _clamp_score(round(clarity * 0.35 + structure * 0.3 + fit * 0.35))

    summary = (
        f"Local rubric review ({word_count} words): "
        + ("Strong foundation ready for final polish." if overall >= 80 else "Solid starting draft—sharpen specifics and program fit to raise impact.")
    )

    return DocumentReviewResponse(
        overallScore=overall,
        clarityScore=clarity,
        structureScore=structure,
        fitScore=fit,
        wordCount=word_count,
        summary=summary,
        strengths=strengths or ["Clear intent to apply for international study."],
        improvements=improvements or ["Ask a mentor or professor for one final read-through."],
    )


def _heuristic_cv_review(
    request: DocumentReviewRequest, text: str, word_count: int
) -> DocumentReviewResponse:
    lower = text.lower()
    metrics_count = len(re.findall(r"\b\d+(?:\.\d+)?%?\b", text))
    action_hits = sum(
        1
        for verb in (
            "developed", "designed", "built", "led", "published", "implemented",
            "analyzed", "optimized", "researched", "trained", "authored",
        )
        if verb in lower
    )
    section_hits = sum(
        1
        for sec in ("education", "experience", "research", "project", "skill", "publication")
        if sec in lower
    )
    strengths: list[str] = []
    improvements: list[str] = []

    clarity = 60 + min(24, action_hits * 6) + (10 if metrics_count >= 3 else 0)
    if action_hits >= 2:
        strengths.append("Uses strong action verbs to describe accomplishments.")
    else:
        improvements.append("Start bullet points with active verbs (Designed, Published, Built, Optimized).")
    if metrics_count >= 3:
        strengths.append("Includes quantified metrics/numbers that strengthen credibility.")
    else:
        improvements.append("Quantify impact with numbers (dataset size, speedup %, GPA, team size, users).")

    structure = 55 + min(30, section_hits * 7) + (10 if 250 <= word_count <= 1200 else 0)
    if section_hits >= 3:
        strengths.append(f"Recognizes {section_hits} standard academic CV sections.")
    else:
        improvements.append("Include clear headings: Education, Research/Projects, Experience, Publications, and Skills.")
    if word_count > 1200:
        improvements.append("Trim older or repetitive bullets so admissions committees can scan quickly.")

    fit = 62
    if _clean(request.targetProgram) and request.targetProgram.lower() in lower:
        fit += 18
        strengths.append(f"Shows alignment with {request.targetProgram}.")
    if "research" in lower or "thesis" in lower or "publication" in lower:
        fit += 14
        strengths.append("Highlights research background valued by graduate committees.")
    else:
        improvements.append("Add a Research Interests or Thesis/Capstone section aligned with your target lab.")

    clarity = _clamp_score(clarity)
    structure = _clamp_score(structure)
    fit = _clamp_score(fit)
    overall = _clamp_score(round(clarity * 0.35 + structure * 0.3 + fit * 0.35))
    return DocumentReviewResponse(
        overallScore=overall,
        clarityScore=clarity,
        structureScore=structure,
        fitScore=fit,
        wordCount=word_count,
        summary=(
            f"Local CV rubric review ({word_count} words): "
            + ("Strong, ATS-friendly academic CV." if overall >= 80 else "Solid base—quantify outcomes and highlight research alignment.")
        ),
        strengths=strengths or ["Clean starting academic CV draft."],
        improvements=improvements or ["Check dates and reverse-chronological ordering across all sections."],
    )


def _parse_cold_email_json(raw: str, request: ColdEmailRequest) -> ColdEmailResponse:
    cleaned = raw.strip()
    if cleaned.startswith("```"):
        cleaned = re.sub(r"^```(?:json)?\s*", "", cleaned)
        cleaned = re.sub(r"\s*```$", "", cleaned)
    try:
        data = json.loads(cleaned)
    except json.JSONDecodeError:
        match = re.search(r"\{.*\}", cleaned, re.DOTALL)
        if not match:
            raise LLMError("The AI provider returned malformed cold email JSON.", status_code=502)
        try:
            data = json.loads(match.group(0))
        except json.JSONDecodeError as exc:
            raise LLMError("The AI provider returned malformed cold email JSON.", status_code=502) from exc

    subject = str(data.get("subject") or "").strip()
    body = str(data.get("body") or "").strip()
    if not subject or not body:
        return _fallback_cold_email(request)
    return ColdEmailResponse(subject=subject, body=body)


def _fallback_cold_email(request: ColdEmailRequest) -> ColdEmailResponse:
    prof = request.professorName.strip()
    uni = request.universityName.strip()
    program = _clean(request.programName) or "graduate studies"
    intake = _clean(request.intendedIntake) or "the upcoming intake"
    topic = request.researchTopic.strip()
    applicant = _clean(request.applicantName) or "[Your Name]"
    lab_line = (
        f" I was especially interested in {_clean(request.paperOrLab)}."
        if _clean(request.paperOrLab)
        else ""
    )

    subject = f"Prospective {program} applicant ({intake}) — {topic[:60]}"
    body = (
        f"Dear Professor {prof},\n\n"
        f"I hope you are doing well. I am preparing to apply for {program} at {uni} "
        f"for {intake} and am writing to ask whether you expect to supervise new students "
        f"working on {topic}.{lab_line}\n\n"
        f"Briefly, my background includes: {request.applicantSummary.strip()}\n\n"
        "I have attached my CV and transcript for convenience. If your group has openings "
        "or a recommended way to align my application, I would greatly appreciate a short "
        "reply.\n\n"
        f"Thank you for your time and consideration.\n\nBest regards,\n{applicant}"
    )
    return ColdEmailResponse(subject=subject, body=body)


# ---- provider prompt (never logged) --------------------------------------


def _build_user_prompt(request: DocumentGenerateRequest) -> str:
    profile = request.profile
    application = request.application
    lines = [
        f"Document type: {_document_label(request.documentType)}",
        "",
        "Applicant profile:",
        f"- Full name: {_clean(profile.fullName) or 'Not provided'}",
        f"- Nationality: {_clean(profile.nationality) or 'Not provided'}",
        f"- Country of residence: {_clean(profile.countryOfResidence) or 'Not provided'}",
        f"- Target country: {_clean(profile.targetCountry) or 'Not provided'}",
        f"- Target degree level: {_clean(profile.targetDegreeLevel) or 'Not provided'}",
        f"- Target field: {_clean(profile.targetField) or 'Not provided'}",
        f"- Intended intake: {_clean(profile.intendedIntake) or 'Not provided'}",
    ]

    if profile.educations:
        lines.append("")
        lines.append("Education:")
        for education in profile.educations:
            details = [
                f"{education.degreeLevel} in {education.fieldOfStudy} at {education.institution}",
                f"{education.startDate.isoformat()} to "
                f"{education.endDate.isoformat() if education.endDate else 'present'}",
            ]
            if _clean(education.country):
                details.append(f"country: {education.country}")
            if education.gpa is not None:
                scale = (
                    f"/{education.gradingScale:g}"
                    if education.gradingScale is not None
                    else ""
                )
                details.append(f"GPA: {education.gpa:g}{scale}")
            lines.append("- " + "; ".join(details))

    if profile.workExperiences:
        lines.append("")
        lines.append("Work experience:")
        for work in profile.workExperiences:
            details = [
                f"{work.jobTitle} at {work.employer}",
                f"{work.startDate.isoformat()} to "
                f"{'present' if work.current else (work.endDate.isoformat() if work.endDate else 'present')}",
            ]
            if _clean(work.description):
                details.append(_clean(work.description) or "")
            lines.append("- " + "; ".join(details))

    if profile.languageTests:
        lines.append("")
        lines.append("Language tests:")
        for test in profile.languageTests:
            lines.append(
                f"- {test.testType}: overall {test.overallScore:g} "
                f"(tested {test.testDate.isoformat()})"
            )

    if profile.standardizedTests:
        lines.append("")
        lines.append("Standardized academic tests:")
        for test in profile.standardizedTests:
            parts = [f"{test.testType}: total {test.totalScore:g}"]
            if test.verbalScore is not None:
                parts.append(f"verbal/R&W {test.verbalScore:g}")
            if test.quantScore is not None:
                parts.append(f"quant/math {test.quantScore:g}")
            if test.writingScore is not None:
                parts.append(f"AW {test.writingScore:g}")
            lines.append("- " + ", ".join(parts) + f" (tested {test.testDate.isoformat()})")

    if application is not None:
        lines.append("")
        lines.append("Target application:")
        lines.append(
            f"- University: {_clean(application.universityName) or 'Not provided'}"
        )
        lines.append(f"- Program: {_clean(application.programName) or 'Not provided'}")
        lines.append(f"- Country: {_clean(application.country) or 'Not provided'}")
        lines.append(
            f"- Target intake: {_clean(application.targetIntake) or 'Not provided'}"
        )

    notes = _clean(request.extraNotes)
    if notes:
        lines.append("")
        lines.append("Additional notes from the applicant:")
        lines.append(notes)

    target_country = (
        (_clean(application.country) if application else None)
        or _clean(profile.targetCountry)
    )
    lines.extend(
        [
            "",
            format_essay_grounding(target_country),
            "",
            "Write the complete document now as plain text.",
        ]
    )
    return "\n".join(lines)


# ---- deterministic local fallback (no API key) ---------------------------


_DOCUMENT_LABELS = {
    "SOP": "Statement of Purpose",
    "COVER_LETTER": "Cover Letter",
    "MOTIVATION_LETTER": "Motivation Letter",
    "OTHER": "Application Document",
}


def _document_label(document_type: str) -> str:
    return _DOCUMENT_LABELS[document_type]


def _clean(value: Optional[str]) -> Optional[str]:
    if value is None:
        return None
    trimmed = value.strip()
    return trimmed or None


def _degree_phrase(degree_level: str) -> str:
    return degree_level.replace("_", " ").capitalize()


def _latest_education(educations: list[Education]) -> Optional[Education]:
    if not educations:
        return None
    return max(educations, key=lambda item: (item.endDate or date.max, item.startDate))


def _latest_work(work_experiences: list[WorkExperience]) -> Optional[WorkExperience]:
    if not work_experiences:
        return None
    return max(
        work_experiences,
        key=lambda item: (
            date.max if item.current else (item.endDate or date.max),
            item.startDate,
        ),
    )


def _latest_language_test(tests: list[LanguageTest]) -> Optional[LanguageTest]:
    if not tests:
        return None
    return max(tests, key=lambda item: item.testDate)


def _fallback_document(request: DocumentGenerateRequest) -> str:
    profile = request.profile
    application = request.application
    name = _clean(profile.fullName) or "The applicant"
    latest_education = _latest_education(profile.educations)
    latest_work = _latest_work(profile.workExperiences)
    latest_test = _latest_language_test(profile.languageTests)

    target_field = (
        _clean(profile.targetField)
        or (_clean(latest_education.fieldOfStudy) if latest_education else None)
        or "the chosen field"
    )
    university = _clean(application.universityName) if application else None
    program = _clean(application.programName) if application else None
    country = (
        (_clean(application.country) if application else None)
        or _clean(profile.targetCountry)
    )
    intake = (
        (_clean(application.targetIntake) if application else None)
        or _clean(profile.intendedIntake)
    )
    notes = _clean(request.extraNotes)

    if program and university:
        target_clause = f"the {program} programme at {university}"
    elif program:
        target_clause = f"the {program} programme"
    elif university:
        target_clause = f"{university}"
    else:
        target_clause = f"a programme in {target_field}"

    country_clause = f" in {country}" if country else ""
    intake_clause = f" for the {intake} intake" if intake else ""

    education_text = ""
    if latest_education is not None:
        degree = _degree_phrase(latest_education.degreeLevel)
        sentence = (
            f"My most recent academic experience was my {degree} in "
            f"{latest_education.fieldOfStudy} at {latest_education.institution}"
        )
        if _clean(latest_education.country):
            sentence += f" in {latest_education.country}"
        if latest_education.gpa is not None:
            scale = (
                f"/{latest_education.gradingScale:g}"
                if latest_education.gradingScale is not None
                else ""
            )
            sentence += f", where I achieved a GPA of {latest_education.gpa:g}{scale}"
        education_text = sentence + "."

    work_text = ""
    if latest_work is not None:
        work_text = (
            f"I have worked as a {latest_work.jobTitle} at {latest_work.employer}"
        )
        description = _clean(latest_work.description)
        if description:
            work_text += f", where I {description[0].lower() + description[1:]}"
        work_text += "."

    language_text = ""
    if latest_test is not None:
        language_text = (
            f"My {latest_test.testType} overall score is "
            f"{latest_test.overallScore:g}."
        )

    notes_text = (
        f"I would also like to add the following context: {notes}"
        if notes
        else ""
    )

    paragraphs = [paragraph for paragraph in (education_text, work_text, language_text) if paragraph]

    if request.documentType == "SOP":
        body = [
            "STATEMENT OF PURPOSE",
            "",
            name,
            "",
            (
                f"I am writing to express my strong interest in {target_clause}"
                f"{country_clause}{intake_clause}. I am drawn to this path because "
                f"it builds directly on my background in {target_field} and my "
                "long-term goal of applying advanced knowledge to real problems."
            ),
            *paragraphs,
            (
                f"I believe the next step in my education should deepen my "
                f"understanding of {target_field} while giving me the skills to "
                "contribute thoughtfully in a global setting. The programme's "
                "structure and academic environment align closely with my plans, "
                "and I am prepared to bring the same focus and discipline to this "
                "next stage of study."
            ),
        ]
        if notes_text:
            body.append(notes_text)
        body.extend(
            [
                "",
                "Thank you for considering my application.",
                "",
                name,
            ]
        )
        return "\n\n".join(body).strip()

    if request.documentType == "COVER_LETTER":
        body = [
            "COVER LETTER",
            "",
            "Dear Admissions Committee,",
            (
                f"I am writing to apply for {target_clause}{country_clause}{intake_clause}."
            ),
            (
                f"Through my studies and experience in {target_field}, I have "
                "developed a practical foundation that fits the demands of this "
                "programme. I work carefully, communicate clearly, and enjoy "
                "turning new ideas into reliable results."
            ),
            *paragraphs,
            (
                "I would welcome the opportunity to join your academic community "
                "and contribute to its learning environment. Thank you for your "
                "time and consideration."
            ),
        ]
        if notes_text:
            body.append(notes_text)
        body.extend(["", "Sincerely,", name])
        return "\n\n".join(body).strip()

    if request.documentType == "MOTIVATION_LETTER":
        body = [
            "MOTIVATION LETTER",
            "",
            "Dear Selection Committee,",
            (
                f"I am excited to share my motivation for applying to "
                f"{target_clause}{country_clause}{intake_clause}. My interest in "
                f"{target_field} comes from a desire to keep learning and to make "
                "a meaningful contribution in the field."
            ),
            *paragraphs,
            (
                "What motivates me most is the chance to grow alongside people "
                "who care about rigorous thinking and practical impact. I am "
                "eager to take on that challenge and to make the most of every "
                "opportunity the programme offers."
            ),
        ]
        if notes_text:
            body.append(notes_text)
        body.extend(["", "Warm regards,", name])
        return "\n\n".join(body).strip()

    body = [
        "APPLICATION DOCUMENT",
        "",
        name,
        (
            f"This document supports my application for {target_clause}"
            f"{country_clause}{intake_clause}."
        ),
        (
            f"My background and current goals in {target_field} are the main "
            "reasons for this application. I have prepared carefully and look "
            "forward to contributing to the programme."
        ),
        *paragraphs,
    ]
    if notes_text:
        body.append(notes_text)
    body.extend(["", name])
    return "\n\n".join(body).strip()
