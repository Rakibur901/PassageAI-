"""Mock visa interview routes (F15).

Stateless: every request carries the visa context and the conversation so far.
When no provider key is configured (or during local development and tests) the
router returns deterministic, non-empty questions and feedback so the feature
still works without a network call.
"""

import json
import re
from typing import Literal, Optional

from fastapi import APIRouter
from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel

from app.config import get_settings
from app.knowledge import format_visa_grounding
from app.llm import LLMError, chat_completion

router = APIRouter(prefix="/ai/interview", tags=["interview"])

INTERVIEWER_SYSTEM_PROMPT = (
    "You are a strict, realistic visa officer conducting a mock student-visa "
    "interview. Ask exactly one short question at a time about the applicant's "
    "study plans, funding, ties to their home country, work or study history, "
    "language ability, and any visa risk factors. Do not answer for the "
    "applicant, do not give advice in the question, and do not ask about "
    "sensitive personal data. Reply with the question text only."
)

FEEDBACK_SYSTEM_PROMPT = (
    "You are a strict, realistic visa officer evaluating a mock student-visa "
    "interview transcript. Return ONLY valid JSON in the shape "
    '{"score": <integer 0-100>, "feedback": "<short constructive feedback>"}. '
    "Do not include markdown, code fences or any other text."
)


class _CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class RiskFactor(_CamelModel):
    category: str
    description: str
    severity: str


class VisaContext(_CamelModel):
    destination_country: Optional[str] = None
    university_name: Optional[str] = None
    program_name: Optional[str] = None
    target_intake: Optional[str] = None
    risk_level: Optional[str] = None
    risk_recommendations: Optional[str] = None
    risk_factors: Optional[list[RiskFactor]] = None


class InterviewMessage(_CamelModel):
    speaker: Literal["INTERVIEWER", "APPLICANT"]
    content: str


class InterviewRequest(_CamelModel):
    visa_context: Optional[VisaContext] = None
    messages: list[InterviewMessage] = Field(default_factory=list)


class NextQuestionResponse(BaseModel):
    question: str


class FeedbackResponse(BaseModel):
    score: int
    feedback: str


def _clean(value: Optional[str]) -> str:
    return value.strip() if isinstance(value, str) else ""


def _context_phrase(context: VisaContext) -> str:
    university = _clean(context.university_name)
    program = _clean(context.program_name)
    country = _clean(context.destination_country)
    if program and university and country:
        return f"{program} at {university} in {country}"
    if program and university:
        return f"{program} at {university}"
    if university and country:
        return f"your studies at {university} in {country}"
    if university:
        return f"your studies at {university}"
    if program and country:
        return f"{program} in {country}"
    if program:
        return program
    if country:
        return f"your studies in {country}"
    return "your studies abroad"


def _fallback_questions(context: VisaContext) -> list[str]:
    phrase = _context_phrase(context)
    questions = [
        (
            f"Thank you for coming in. Could you tell me why you chose {phrase}"
            " and what you hope to gain from it?"
        ),
        (
            "How are you planning to pay for your tuition and living costs "
            "while you are studying?"
        ),
        (
            "What do you plan to do after you finish your programme, and how "
            "does that connect to your plans back home?"
        ),
        (
            "What ties do you have to your home country, such as family, "
            "property or a job you expect to return to?"
        ),
        (
            "Can you tell me about your work and study history so far? "
            "Explain any gaps between them."
        ),
        (
            "How would you describe your English language ability, and how "
            "have you prepared to study in English?"
        ),
    ]
    for factor in context.risk_factors or []:
        category = _clean(factor.category).replace("_", " ").lower() or "visa"
        description = _clean(factor.description)
        if description:
            questions.append(
                f"I would like to follow up on the {category} concern in your "
                f"file: {description} What can you tell me about that?"
            )
        else:
            questions.append(
                f"I would like to follow up on the {category} concern in your "
                "file. What can you tell me about that?"
            )
    return questions


def _fallback_question(context: VisaContext, messages: list[InterviewMessage]) -> str:
    questions = _fallback_questions(context)
    answer_count = sum(1 for message in messages if message.speaker == "APPLICANT")
    index = answer_count % len(questions)
    candidate = questions[index]

    last_interviewer = next(
        (
            message.content.strip()
            for message in reversed(messages)
            if message.speaker == "INTERVIEWER" and message.content.strip()
        ),
        None,
    )
    if candidate == last_interviewer:
        candidate = questions[(index + 1) % len(questions)]
    return candidate


def _transcript(messages: list[InterviewMessage]) -> str:
    if not messages:
        return "(no conversation yet)"
    return "\n".join(
        f"{message.speaker}: {message.content.strip()}" for message in messages
    )


def _user_prompt(context: VisaContext, messages: list[InterviewMessage]) -> str:
    lines = [
        "Visa interview context:",
        f"- Destination country: {_clean(context.destination_country) or 'not provided'}",
        f"- University: {_clean(context.university_name) or 'not provided'}",
        f"- Programme: {_clean(context.program_name) or 'not provided'}",
        f"- Target intake: {_clean(context.target_intake) or 'not provided'}",
        f"- Risk level: {_clean(context.risk_level) or 'not provided'}",
        f"- Risk recommendations: {_clean(context.risk_recommendations) or 'not provided'}",
    ]
    factors = context.risk_factors or []
    if factors:
        lines.append("Visa risk factors:")
        for factor in factors:
            lines.append(
                f"- {factor.category} ({factor.severity}): {factor.description}"
            )
    lines.append("")
    lines.append(format_visa_grounding(context.destination_country))
    lines.append("")
    lines.append("Conversation so far:")
    lines.append(_transcript(messages))
    lines.append("")
    lines.append(
        "Ask the applicant the next single question for this mock visa interview. "
        "Do not repeat a question that has already been asked."
    )
    return "\n".join(lines)


def _feedback_prompt(context: VisaContext, messages: list[InterviewMessage]) -> str:
    lines = [
        "Evaluate this mock student-visa interview and return strict JSON only.",
        f"- Destination country: {_clean(context.destination_country) or 'not provided'}",
        f"- University: {_clean(context.university_name) or 'not provided'}",
        f"- Programme: {_clean(context.program_name) or 'not provided'}",
        f"- Risk level: {_clean(context.risk_level) or 'not provided'}",
        f"- Risk recommendations: {_clean(context.risk_recommendations) or 'not provided'}",
        "",
        format_visa_grounding(context.destination_country),
        "",
        "Transcript:",
        _transcript(messages),
    ]
    return "\n".join(lines)


def _strip_code_fences(text: str) -> str:
    stripped = text.strip()
    if not stripped.startswith("```"):
        return stripped
    lines = stripped.splitlines()
    if lines:
        lines = lines[1:]
    if lines and lines[-1].strip().startswith("```"):
        lines = lines[:-1]
    return "\n".join(lines).strip()


def _parse_feedback(text: str) -> FeedbackResponse:
    cleaned = _strip_code_fences(text)
    try:
        payload = json.loads(cleaned)
    except (TypeError, ValueError):
        match = re.search(r"\{.*\}", cleaned, re.DOTALL)
        if not match:
            raise LLMError(
                "The AI provider returned an unexpected response.", 502
            )
        try:
            payload = json.loads(match.group(0))
        except (TypeError, ValueError) as exc:
            raise LLMError(
                "The AI provider returned an unexpected response.", 502
            ) from exc
    if not isinstance(payload, dict):
        raise LLMError("The AI provider returned an unexpected response.", 502)
    score = payload.get("score")
    feedback = payload.get("feedback")
    if (
        not isinstance(score, int)
        or isinstance(score, bool)
        or not isinstance(feedback, str)
        or not feedback.strip()
    ):
        raise LLMError("The AI provider returned an unexpected response.", 502)
    clamped = max(0, min(100, score))
    return FeedbackResponse(score=clamped, feedback=feedback.strip())


def _fallback_feedback_for_context(
    context: VisaContext, messages: list[InterviewMessage]
) -> FeedbackResponse:
    answers = [
        message.content.strip()
        for message in messages
        if message.speaker == "APPLICANT" and message.content.strip()
    ]
    answer_count = len(answers)
    total_chars = sum(len(answer) for answer in answers)
    score = min(5, answer_count) * 10 + min(10, total_chars // 20) * 5
    score = max(0, min(100, score))

    if answer_count == 0:
        return FeedbackResponse(
            score=0,
            feedback=(
                "No answers were recorded, so there is not enough to score. "
                "Practise answering each question in full sentences."
            ),
        )

    answer_label = "answer" if answer_count == 1 else "answers"
    phrase = _context_phrase(context)
    feedback = (
        f"You gave {answer_count} {answer_label} covering {phrase} "
        f"({total_chars} characters in total). Keep answers concise and "
        "specific, and support your study plans with clear evidence about "
        "funding, your plans after graduation and your ties to home."
    )
    return FeedbackResponse(score=score, feedback=feedback)


@router.post("/next", response_model=NextQuestionResponse)
async def next_question(request: InterviewRequest) -> NextQuestionResponse:
    context = request.visa_context or VisaContext()
    if get_settings().provider_configured:
        reply = await chat_completion(
            INTERVIEWER_SYSTEM_PROMPT,
            _user_prompt(context, request.messages),
            temperature=0.45,
        )
        question = reply.strip()
        if not question:
            raise LLMError(
                "The AI provider returned an unexpected response.", 502
            )
        return NextQuestionResponse(question=question)
    return NextQuestionResponse(question=_fallback_question(context, request.messages))


@router.post("/feedback", response_model=FeedbackResponse)
async def interview_feedback(request: InterviewRequest) -> FeedbackResponse:
    context = request.visa_context or VisaContext()
    if get_settings().provider_configured:
        reply = await chat_completion(
            FEEDBACK_SYSTEM_PROMPT,
            _feedback_prompt(context, request.messages),
            temperature=0.15,
            json_mode=True,
        )
        return _parse_feedback(reply)
    return _fallback_feedback_for_context(context, request.messages)
