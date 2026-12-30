"""Curated, official-source-grounded country guidance and free AI provider directory.

Every URL below points to an official government immigration portal or national
scholarship program so Passage AI grounds mock interviews, document generation,
and essay reviews in real country frameworks instead of generic LLM guesses.

Note: Dynamic fees, deadlines, and policy updates change frequently, so prompts
instruct the model never to invent exact fee figures beyond what is supplied and
to point applicants to the official portal for live verification.
"""

from dataclasses import dataclass
from typing import Optional


@dataclass(frozen=True)
class CountryGuidance:
    country: str
    visa_name: str
    authority: str
    portal_url: str
    scholarship_portal_name: str
    scholarship_portal_url: str
    interview_focus: tuple[str, ...]
    essay_style: str


@dataclass(frozen=True)
class FreeAiProviderInfo:
    id: str
    name: str
    signup_url: str
    env_keys: tuple[str, ...]
    default_base_url: str
    default_model: str
    notes: str


FREE_AI_PROVIDERS: tuple[FreeAiProviderInfo, ...] = (
    FreeAiProviderInfo(
        id="gemini",
        name="Google AI Studio (Gemini)",
        signup_url="https://aistudio.google.com/apikey",
        env_keys=("AI_API_KEY", "AI_BASE_URL", "AI_MODEL"),
        default_base_url="https://generativelanguage.googleapis.com/v1beta/openai",
        default_model="gemini-2.5-flash",
        notes="Free tier, no credit card required. Very large context window and strong instruction following.",
    ),
    FreeAiProviderInfo(
        id="groq",
        name="Groq",
        signup_url="https://console.groq.com/keys",
        env_keys=("GROQ_API_KEY", "GROQ_MODEL"),
        default_base_url="https://api.groq.com/openai/v1",
        default_model="llama-3.3-70b-versatile",
        notes="Free tier, no credit card required. Very fast OpenAI-compatible inference for Llama 3.3 70B.",
    ),
    FreeAiProviderInfo(
        id="openrouter",
        name="OpenRouter (:free router)",
        signup_url="https://openrouter.ai/keys",
        env_keys=("OPENROUTER_API_KEY", "OPENROUTER_MODEL"),
        default_base_url="https://openrouter.ai/api/v1",
        default_model="openrouter/free",
        notes="Free tier, no credit card required. Auto-routes to available zero-cost models supporting JSON output.",
    ),
    FreeAiProviderInfo(
        id="cloudflare",
        name="Cloudflare Workers AI",
        signup_url="https://dash.cloudflare.com/",
        env_keys=("CLOUDFLARE_API_TOKEN", "CLOUDFLARE_ACCOUNT_ID", "CLOUDFLARE_MODEL"),
        default_base_url="https://api.cloudflare.com/client/v4/accounts/{account_id}/ai/v1",
        default_model="@cf/meta/llama-3.3-70b-instruct-fp8-fast",
        notes="Permanent free daily Neurons allowance, no credit card required.",
    ),
)


COUNTRY_GUIDANCE: tuple[CountryGuidance, ...] = (
    CountryGuidance(
        country="United Kingdom",
        visa_name="Student Visa (Student Route)",
        authority="UK Visas and Immigration (UKVI)",
        portal_url="https://www.gov.uk/student-visa",
        scholarship_portal_name="Chevening & Commonwealth Scholarships",
        scholarship_portal_url="https://www.chevening.org/",
        interview_focus=(
            "Confirmation of Acceptance for Studies (CAS) details and exact course modules",
            "28-consecutive-day financial maintenance rule and Immigration Health Surcharge (IHS)",
            "credibility check on why the UK and that specific university fit prior study",
        ),
        essay_style="Concise UK Personal Statement / SOP style (~500–750 words): academic preparedness, specific module relevance, and clear career trajectory.",
    ),
    CountryGuidance(
        country="United States",
        visa_name="F-1 Student Visa",
        authority="U.S. Department of State & DHS (SEVP)",
        portal_url="https://travel.state.gov/",
        scholarship_portal_name="Fulbright Foreign Student Program",
        scholarship_portal_url="https://foreign.fulbrightonline.org/",
        interview_focus=(
            "Form I-20 funding plan, sponsor relationship, and liquid funds for year one",
            "INA Section 214(b) non-immigrant intent and concrete ties to the home country",
            "specific reasons for choosing the U.S. university, faculty, or lab over local options",
        ),
        essay_style="Evidence-driven US Statement of Purpose (750–1,000 words): research or project impact, faculty/lab alignment, and distinct future contribution.",
    ),
    CountryGuidance(
        country="Canada",
        visa_name="Study Permit",
        authority="Immigration, Refugees and Citizenship Canada (IRCC)",
        portal_url="https://www.canada.ca/en/immigration-refugees-citizenship/services/study-canada/study-permit.html",
        scholarship_portal_name="EduCanada Scholarships",
        scholarship_portal_url="https://www.educanada.ca/scholarships-bourses/index.aspx?lang=eng",
        interview_focus=(
            "Letter of Acceptance (LOA) and Provincial/Territorial Attestation Letter (PAL/TAL) where required",
            "proof of tuition plus living funds (including GIC or bank documentation)",
            "logical academic progression and strong home-country ties supporting return after study",
        ),
        essay_style="Clear Statement of Purpose / Study Plan explaining logical progression from past degree, why Canada, and post-graduation goals.",
    ),
    CountryGuidance(
        country="Australia",
        visa_name="Student Visa (Subclass 500)",
        authority="Department of Home Affairs",
        portal_url="https://immi.homeaffairs.gov.au/visas/getting-a-visa/visa-listing/student-500",
        scholarship_portal_name="Australia Awards Scholarships",
        scholarship_portal_url="https://www.dfat.gov.au/people-to-people/australia-awards",
        interview_focus=(
            "Genuine Student (GS) requirement: clear reasons for course, provider, and country",
            "Confirmation of Enrolment (CoE) and Overseas Student Health Cover (OSHC)",
            "financial capacity covering tuition, living expenses, and travel",
        ),
        essay_style="Direct, structured Genuine Student / SOP style tying specific Australian program outcomes to realistic employment value.",
    ),
    CountryGuidance(
        country="Germany",
        visa_name="National Visa for Study Purposes",
        authority="Federal Foreign Office (Auswärtiges Amt)",
        portal_url="https://digital.diplo.de/",
        scholarship_portal_name="DAAD Scholarship Database",
        scholarship_portal_url="https://www.daad.de/en/studying-in-germany/scholarships/",
        interview_focus=(
            "blocked account (Sperrkonto) or official scholarship confirmation",
            "university admission letter, APS/uni-assist verification if applicable, and language readiness",
            "coherent link between bachelor modules and the German target program",
        ),
        essay_style="Structured, factual Motivation Letter: academic foundation, course module fit, research orientation, and minimal fluff.",
    ),
    CountryGuidance(
        country="Netherlands",
        visa_name="MVV & Residence Permit for Study",
        authority="Immigration and Naturalisation Service (IND)",
        portal_url="https://ind.nl/en/study",
        scholarship_portal_name="NL Scholarship (Study in NL)",
        scholarship_portal_url="https://www.studyinnl.org/finances/nl-scholarship",
        interview_focus=(
            "university-sponsored MVV/residence permit steps and timely tuition deposit",
            "sufficient living funds and academic readiness for research vs. applied sciences (HBO) track",
            "housing plan and realistic post-study objectives",
        ),
        essay_style="Direct, structured Motivation Letter emphasizing analytical readiness, specific track fit, and independent study skills.",
    ),
    CountryGuidance(
        country="Sweden",
        visa_name="Residence Permit for Higher Education",
        authority="Swedish Migration Agency (Migrationsverket)",
        portal_url="https://www.migrationsverket.se/English/Private-individuals/Studying-in-sweden.html",
        scholarship_portal_name="Swedish Institute Scholarships",
        scholarship_portal_url="https://si.se/en/apply/scholarships/",
        interview_focus=(
            "proof of first-installment tuition payment or official scholarship award",
            "own-name maintenance funds and comprehensive health insurance coverage",
            "clear academic motivation aligned with the program syllabus",
        ),
        essay_style="Reflective, purpose-led Motivation Letter highlighting sustainability, societal impact, teamwork, and clear academic focus.",
    ),
    CountryGuidance(
        country="Finland",
        visa_name="Student Residence Permit",
        authority="Finnish Immigration Service (Migri)",
        portal_url="https://migri.fi/en/study-in-finland",
        scholarship_portal_name="Study in Finland Scholarships",
        scholarship_portal_url="https://www.studyinfinland.fi/scholarships",
        interview_focus=(
            "monthly subsistence funds and valid health insurance for the full study duration",
            "strong academic match and tuition payment or scholarship confirmation",
            "study plan feasibility and realistic budgeting",
        ),
        essay_style="Focused, practical Motivation Letter showing academic fit, independent problem solving, and career clarity.",
    ),
    CountryGuidance(
        country="Switzerland",
        visa_name="National Student Visa (Type D)",
        authority="State Secretariat for Migration (SEM)",
        portal_url="https://www.swiss-visa.ch",
        scholarship_portal_name="Swiss Government Excellence Scholarships",
        scholarship_portal_url="https://www.sbfi.admin.ch/sbfi/en/home/education/scholarships-and-grants/swiss-government-excellence-scholarships.html",
        interview_focus=(
            "cantonal approval timelines and recognized-bank proof of funds",
            "strict academic admission and language competence",
            "clear post-study departure or career plan",
        ),
        essay_style="Precise, understated Motivation Letter grounded in academic rigor, research projects, and specific lab/faculty alignment.",
    ),
    CountryGuidance(
        country="Ireland",
        visa_name="Long Stay Study Visa (D)",
        authority="Irish Immigration Service Delivery (ISD)",
        portal_url="https://www.irishimmigration.ie/coming-to-study-in-ireland/",
        scholarship_portal_name="Government of Ireland Scholarships",
        scholarship_portal_url="https://hea.ie/policy/internationalisation/goi-ies/",
        interview_focus=(
            "evidence of tuition fee payment or scholarship plus full living-cost access",
            "explanations for any study gaps and clear link to prior qualification",
            "private medical insurance and intent to comply with student visa rules",
        ),
        essay_style="Clear, grounded SOP explaining course relevance, career progression, and readiness for postgraduate study in Ireland.",
    ),
    CountryGuidance(
        country="Singapore",
        visa_name="Student's Pass (STP)",
        authority="Immigration & Checkpoints Authority (ICA)",
        portal_url="https://www.ica.gov.sg/",
        scholarship_portal_name="SINGA & University Graduate Awards",
        scholarship_portal_url="https://www.a-star.edu.sg/Scholarships/for-graduate-studies/singapore-international-graduate-award-singa",
        interview_focus=(
            "In-Principle Approval (IPA) steps through the university and SOLAR",
            "verified tuition/living funding and medical check requirements",
            "academic strength and alignment with research or industry goals",
        ),
        essay_style="Crisp, results-oriented SOP highlighting quantitative outcomes, research/engineering rigor, and concrete program fit.",
    ),
    CountryGuidance(
        country="Japan",
        visa_name="Student Visa (CoE Required)",
        authority="Ministry of Foreign Affairs (MOFA) & ISA",
        portal_url="https://www.mofa.go.jp/j_info/visit/visa/",
        scholarship_portal_name="MEXT Japanese Government Scholarship",
        scholarship_portal_url="https://www.studyinjapan.go.jp/en/planning/scholarships/",
        interview_focus=(
            "Certificate of Eligibility (CoE) sponsorship through the host institution",
            "financial sponsor stability and clear source of tuition/living funds",
            "specific research/study plan and language preparation (English-track or Japanese)",
        ),
        essay_style="Structured Research/Study Plan style: problem statement, methodology, advisor fit, and long-term contribution.",
    ),
    CountryGuidance(
        country="South Korea",
        visa_name="D-2 Student Visa",
        authority="Korea Visa Portal (Ministry of Justice)",
        portal_url="https://www.visa.go.kr",
        scholarship_portal_name="Global Korea Scholarship (GKS)",
        scholarship_portal_url="https://www.studyinkorea.go.kr/",
        interview_focus=(
            "Certificate of Admission and recent bank balance certificate",
            "previous academic credentials and apostille/consular verification",
            "clear study goals and post-graduation plan",
        ),
        essay_style="Personal Statement & Study Plan: academic growth, motivation for Korea, concrete semester-by-semester learning goals.",
    ),
    CountryGuidance(
        country="Malaysia",
        visa_name="Student Pass (EMGS)",
        authority="Education Malaysia Global Services (EMGS)",
        portal_url="https://visa.educationmalaysia.gov.my",
        scholarship_portal_name="Malaysia International Scholarship (MIS)",
        scholarship_portal_url="https://biasiswa.mohe.gov.my/INTER/index.php",
        interview_focus=(
            "Visa Approval Letter (VAL) status through EMGS",
            "health screening readiness and valid financial support documentation",
            "genuine study plan and course alignment",
        ),
        essay_style="Practical, well-structured SOP emphasizing academic continuity, regional relevance, and clear career outcomes.",
    ),
    CountryGuidance(
        country="New Zealand",
        visa_name="Fee Paying Student Visa",
        authority="Immigration New Zealand",
        portal_url="https://www.immigration.govt.nz/new-zealand-visas",
        scholarship_portal_name="Manaaki New Zealand Scholarships",
        scholarship_portal_url="https://www.nzscholarships.govt.nz/",
        interview_focus=(
            "Offer of Place, tuition payment evidence, and verifiable living funds",
            "medical and chest X-ray requirements plus approved student insurance",
            "genuine temporary intent and realistic career plan",
        ),
        essay_style="Clear, honest SOP connecting past achievements to the specific New Zealand qualification and measurable future goals.",
    ),
    CountryGuidance(
        country="France",
        visa_name="Long-Stay Student Visa (VLS-TS)",
        authority="France-Visas & Campus France",
        portal_url="https://france-visas.gouv.fr/",
        scholarship_portal_name="Campus France Eiffel Excellence Scholarship",
        scholarship_portal_url="https://www.campusfrance.org/en/eiffel-scholarship-program-of-excellence",
        interview_focus=(
            "Campus France (Études en France) interview coherence and academic progression",
            "proof of monthly financial resources and accommodation arrangements",
            "French or English proficiency matching the program language",
        ),
        essay_style="Coherent French Motivation Letter (Lettre de Motivation): logical academic arc, program rationale, and professional project.",
    ),
    CountryGuidance(
        country="Italy",
        visa_name="Type D Study Visa",
        authority="Italian Ministry of Foreign Affairs",
        portal_url="https://vistoperitalia.esteri.it/home/en",
        scholarship_portal_name="MAECI Italian Government Grants",
        scholarship_portal_url="https://studyinitaly.esteri.it/",
        interview_focus=(
            "Universitaly pre-enrolment summary and Declaration of Value / CIMEA steps",
            "verifiable living funds, accommodation proof, and health insurance",
            "clarity on academic track, language readiness, and career plan",
        ),
        essay_style="Focused Motivation Letter connecting prior coursework to the Italian curriculum, faculty strengths, and clear post-study plan.",
    ),
)

_BY_COUNTRY = {item.country.lower(): item for item in COUNTRY_GUIDANCE}
_ALIASES = {
    "uk": "united kingdom",
    "u.k.": "united kingdom",
    "great britain": "united kingdom",
    "england": "united kingdom",
    "us": "united states",
    "u.s.": "united states",
    "usa": "united states",
    "u.s.a.": "united states",
    "america": "united states",
    "korea": "south korea",
    "republic of korea": "south korea",
    "holland": "netherlands",
    "the netherlands": "netherlands",
    "nz": "new zealand",
}


def get_country_guidance(country: Optional[str]) -> Optional[CountryGuidance]:
    if not country:
        return None
    normalized = country.strip().lower()
    if not normalized:
        return None
    resolved = _ALIASES.get(normalized, normalized)
    return _BY_COUNTRY.get(resolved)


def format_visa_grounding(country: Optional[str]) -> str:
    guidance = get_country_guidance(country)
    if guidance is None:
        return (
            "General grounding: Focus on official student-visa pillars—academic coherence, "
            "verifiable funding, language readiness, and home-country ties. Do not invent "
            "exact visa fees or policy dates."
        )
    focus_lines = "; ".join(guidance.interview_focus)
    return (
        f"Official visa framework for {guidance.country}: {guidance.visa_name} "
        f"(authority: {guidance.authority}; official portal: {guidance.portal_url}). "
        f"Key official evaluation areas: {focus_lines}. "
        "Do NOT invent changing exact fee amounts, processing timelines, or policy dates—"
        "refer applicants to the official portal for live figures."
    )


def format_essay_grounding(country: Optional[str]) -> str:
    guidance = get_country_guidance(country)
    if guidance is None:
        return (
            "Admissions style guidance: Use clear, specific, evidence-backed prose "
            "tailored to the target program. Never invent credentials, rankings, or statistics."
        )
    return (
        f"Target country convention ({guidance.country}): {guidance.essay_style} "
        f"Reference official scholarship/funding context only when relevant "
        f"({guidance.scholarship_portal_name}: {guidance.scholarship_portal_url}). "
        "Never invent facts, scores, awards, or faculty names not supplied."
    )


def list_sources_payload() -> dict[str, object]:
    return {
        "freeAiProviders": [
            {
                "id": p.id,
                "name": p.name,
                "signupUrl": p.signup_url,
                "envKeys": list(p.env_keys),
                "defaultBaseUrl": p.default_base_url,
                "defaultModel": p.default_model,
                "notes": p.notes,
            }
            for p in FREE_AI_PROVIDERS
        ],
        "officialVisaSources": [
            {
                "country": g.country,
                "visaName": g.visa_name,
                "authority": g.authority,
                "portalUrl": g.portal_url,
                "scholarshipPortalName": g.scholarship_portal_name,
                "scholarshipPortalUrl": g.scholarship_portal_url,
            }
            for g in COUNTRY_GUIDANCE
        ],
    }
