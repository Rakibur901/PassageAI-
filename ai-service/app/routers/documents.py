"""Document generation routes (F11)."""

from datetime import date
from typing import Literal, Optional

from fastapi import APIRouter
from pydantic import BaseModel, Field

from app.config import get_settings
from app.llm import LLMError, chat_completion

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


@router.post("/generate", response_model=DocumentGenerateResponse)
async def generate_document(
    request: DocumentGenerateRequest,
) -> DocumentGenerateResponse:
    if get_settings().provider_configured:
        content = await chat_completion(
            SYSTEM_PROMPT,
            _build_user_prompt(request),
        )
        text = content.strip() if isinstance(content, str) else ""
        if not text:
            raise LLMError("The AI provider returned an empty document.", status_code=502)
        return DocumentGenerateResponse(content=text)
    return DocumentGenerateResponse(content=_fallback_document(request))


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

    lines.extend(
        [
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
