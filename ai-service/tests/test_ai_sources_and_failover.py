import os
import unittest
from unittest.mock import AsyncMock, MagicMock, patch

import httpx
from fastapi.testclient import TestClient

from app.config import Settings, get_settings
from app.knowledge import (
    COUNTRY_GUIDANCE,
    format_essay_grounding,
    format_visa_grounding,
    get_country_guidance,
)
from app.llm import LLMError, chat_completion
from app.main import app


def _mock_response(status_code: int, json_body: dict) -> MagicMock:
    resp = MagicMock(spec=httpx.Response)
    resp.status_code = status_code
    resp.json.return_value = json_body
    return resp


class KnowledgeGroundingTests(unittest.TestCase):
    def test_covers_all_17_catalog_countries_with_https_official_portals(self) -> None:
        self.assertEqual(len(COUNTRY_GUIDANCE), 17)
        for item in COUNTRY_GUIDANCE:
            self.assertTrue(item.portal_url.startswith("https://"), item.country)
            self.assertTrue(item.scholarship_portal_url.startswith("https://"), item.country)
            self.assertTrue(item.interview_focus, item.country)

    def test_aliases_resolve_and_grounding_mentions_official_framework(self) -> None:
        self.assertEqual(get_country_guidance("USA").country, "United States")
        self.assertEqual(get_country_guidance("UK").country, "United Kingdom")
        self.assertEqual(get_country_guidance("Korea").country, "South Korea")

        self.assertIn("I-20", format_visa_grounding("US"))
        self.assertIn("Sperrkonto", format_visa_grounding("Germany"))
        self.assertIn("CAS", format_visa_grounding("United Kingdom"))
        self.assertIn("PAL", format_visa_grounding("Canada"))
        self.assertIn("DAAD", format_essay_grounding("Germany"))
        self.assertIn("Do NOT invent", format_visa_grounding("Australia"))

    def test_sources_endpoint_exposes_no_secrets(self) -> None:
        client = TestClient(app)
        with patch.dict(
            os.environ,
            {
                "AI_API_KEY": "super-secret-primary",
                "GROQ_API_KEY": "super-secret-groq",
                "AI_MODEL": "gemini-2.5-flash",
                "AI_INTERNAL_API_KEY": "",
            },
            clear=False,
        ):
            response = client.get("/ai/sources")
        self.assertEqual(response.status_code, 200)
        body = response.json()
        serialized = str(body)
        self.assertNotIn("super-secret-primary", serialized)
        self.assertNotIn("super-secret-groq", serialized)
        names = [p["name"] for p in body["configuredProviders"]]
        self.assertEqual(names, ["primary", "groq"])
        self.assertEqual(len(body["officialVisaSources"]), 17)
        self.assertEqual(len(body["freeAiProviders"]), 4)


class MultiProviderFailoverTests(unittest.IsolatedAsyncioTestCase):
    def test_settings_builds_ordered_free_provider_chain(self) -> None:
        with patch.dict(
            os.environ,
            {
                "AI_API_KEY": "gem-key",
                "AI_BASE_URL": "https://generativelanguage.googleapis.com/v1beta/openai",
                "AI_MODEL": "gemini-2.5-flash",
                "GROQ_API_KEY": "groq-key",
                "OPENROUTER_API_KEY": "or-key",
                "CLOUDFLARE_API_TOKEN": "cf-token",
                "CLOUDFLARE_ACCOUNT_ID": "cf-acct",
            },
            clear=True,
        ):
            chain = get_settings().providers
        self.assertEqual([p.name for p in chain], ["primary", "groq", "openrouter", "cloudflare"])
        self.assertEqual(chain[1].base_url, "https://api.groq.com/openai/v1")
        self.assertEqual(chain[2].model, "openrouter/free")
        self.assertIn("cf-acct", chain[3].base_url)

    async def test_fails_over_from_rate_limited_primary_to_groq(self) -> None:
        settings = Settings(
            ai_api_key="gem-key",
            ai_base_url="https://primary.example/v1",
            ai_model="gemini-2.5-flash",
            groq_api_key="groq-key",
        )
        post_mock = AsyncMock(
            side_effect=[
                _mock_response(429, {"error": "rate limited"}),
                _mock_response(
                    200, {"choices": [{"message": {"content": "Answer from Groq"}}]}
                ),
            ]
        )
        fake_client = MagicMock()
        fake_client.__aenter__ = AsyncMock(return_value=fake_client)
        fake_client.__aexit__ = AsyncMock(return_value=False)
        fake_client.post = post_mock

        with patch("app.llm.get_settings", return_value=settings), patch(
            "app.llm.httpx.AsyncClient", return_value=fake_client
        ):
            result = await chat_completion("sys", "usr", temperature=0.2, json_mode=True)

        self.assertEqual(result, "Answer from Groq")
        self.assertEqual(post_mock.await_count, 2)
        first_url = post_mock.await_args_list[0].args[0]
        second_url = post_mock.await_args_list[1].args[0]
        self.assertIn("primary.example", first_url)
        self.assertIn("api.groq.com", second_url)

    async def test_retries_without_response_format_when_provider_returns_400(self) -> None:
        settings = Settings(
            ai_api_key="gem-key",
            ai_base_url="https://primary.example/v1",
            ai_model="some-free-model",
        )
        post_mock = AsyncMock(
            side_effect=[
                _mock_response(400, {"error": "response_format unsupported"}),
                _mock_response(
                    200, {"choices": [{"message": {"content": '{"score": 88, "feedback": "Solid."}'}}]}
                ),
            ]
        )
        fake_client = MagicMock()
        fake_client.__aenter__ = AsyncMock(return_value=fake_client)
        fake_client.__aexit__ = AsyncMock(return_value=False)
        fake_client.post = post_mock

        with patch("app.llm.get_settings", return_value=settings), patch(
            "app.llm.httpx.AsyncClient", return_value=fake_client
        ):
            result = await chat_completion("sys", "usr", temperature=0.15, json_mode=True)

        self.assertIn("88", result)
        first_json = post_mock.await_args_list[0].kwargs["json"]
        second_json = post_mock.await_args_list[1].kwargs["json"]
        self.assertIn("response_format", first_json)
        self.assertNotIn("response_format", second_json)

    async def test_raises_llm_error_when_all_providers_fail(self) -> None:
        settings = Settings(ai_api_key="k1", groq_api_key="k2")
        post_mock = AsyncMock(
            side_effect=[
                _mock_response(503, {}),
                _mock_response(429, {}),
            ]
        )
        fake_client = MagicMock()
        fake_client.__aenter__ = AsyncMock(return_value=fake_client)
        fake_client.__aexit__ = AsyncMock(return_value=False)
        fake_client.post = post_mock

        with patch("app.llm.get_settings", return_value=settings), patch(
            "app.llm.httpx.AsyncClient", return_value=fake_client
        ):
            with self.assertRaises(LLMError) as ctx:
                await chat_completion("sys", "usr")
        self.assertEqual(ctx.exception.status_code, 429)


class ProseWrappedJsonExtractionTests(unittest.TestCase):
    def test_interview_feedback_and_review_extract_json_from_surrounding_text(self) -> None:
        client = TestClient(app)
        settings = Settings(ai_api_key="test-key")
        wrapped_feedback = 'Sure! Here is my evaluation:\n{"score": 79, "feedback": "Good funding detail."}\nHope that helps.'

        with patch("app.routers.interview.get_settings", return_value=settings), patch(
            "app.routers.interview.chat_completion", new=AsyncMock(return_value=wrapped_feedback)
        ):
            res = client.post(
                "/ai/interview/feedback",
                json={"visaContext": {"destinationCountry": "Germany"}, "messages": []},
            )
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json(), {"score": 79, "feedback": "Good funding detail."})

        wrapped_review = (
            'Evaluation:\n{"overallScore": 82, "clarityScore": 85, "structureScore": 80, '
            '"fitScore": 81, "summary": "Strong draft.", "strengths": ["Clear goal"], '
            '"improvements": ["Add lab name"]}\nDone.'
        )
        with patch("app.routers.documents.get_settings", return_value=settings), patch(
            "app.routers.documents.chat_completion", new=AsyncMock(return_value=wrapped_review)
        ):
            rev = client.post(
                "/ai/documents/review",
                json={
                    "documentType": "SOP",
                    "content": "This is a realistic statement of purpose draft with enough words to evaluate cleanly across every rubric category.",
                },
            )
        self.assertEqual(rev.status_code, 200)
        self.assertEqual(rev.json()["overallScore"], 82)


if __name__ == "__main__":
    unittest.main()
