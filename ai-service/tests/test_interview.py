import os
import unittest
from unittest.mock import AsyncMock, patch

from fastapi.testclient import TestClient

from app.config import Settings
from app.main import app


CONTEXT = {
    "destinationCountry": "United Kingdom",
    "universityName": "King's College London",
    "programName": "MSc Computer Science",
    "targetIntake": "Fall 2027",
}


class InterviewRouterTests(unittest.TestCase):
    def setUp(self) -> None:
        self._env_patch = patch.dict(os.environ, {"AI_API_KEY": ""})
        self._env_patch.start()
        self.addCleanup(self._env_patch.stop)
        self.client = TestClient(app)

    def test_routes_are_registered(self) -> None:
        paths = app.openapi()["paths"]
        self.assertIn("/ai/interview/next", paths)
        self.assertIn("/ai/interview/feedback", paths)

    def test_next_returns_non_empty_question_and_advances(self) -> None:
        first = self.client.post(
            "/ai/interview/next",
            json={"visaContext": CONTEXT, "messages": []},
        )
        self.assertEqual(first.status_code, 200)
        first_question = first.json()["question"]
        self.assertTrue(first_question.strip())
        self.assertIn("King's College London", first_question)
        self.assertIn("MSc Computer Science", first_question)
        self.assertIn("United Kingdom", first_question)

        second = self.client.post(
            "/ai/interview/next",
            json={
                "visaContext": CONTEXT,
                "messages": [
                    {"speaker": "INTERVIEWER", "content": first_question},
                    {
                        "speaker": "APPLICANT",
                        "content": "The programme matches my research goals.",
                    },
                ],
            },
        )
        self.assertEqual(second.status_code, 200)
        second_question = second.json()["question"]
        self.assertTrue(second_question.strip())
        self.assertNotEqual(second_question, first_question)

    def test_next_does_not_repeat_the_last_question_back_to_back(self) -> None:
        first = self.client.post(
            "/ai/interview/next",
            json={"visaContext": CONTEXT, "messages": []},
        ).json()["question"]

        repeated = self.client.post(
            "/ai/interview/next",
            json={
                "visaContext": CONTEXT,
                "messages": [{"speaker": "INTERVIEWER", "content": first}],
            },
        )
        self.assertEqual(repeated.status_code, 200)
        self.assertNotEqual(repeated.json()["question"], first)

    def test_next_works_without_context_or_risk_factors(self) -> None:
        response = self.client.post(
            "/ai/interview/next",
            json={
                "visaContext": {
                    "riskFactors": [
                        {
                            "category": "FUNDS",
                            "description": "Funding is not confirmed.",
                            "severity": "HIGH",
                        }
                    ]
                },
                "messages": [
                    {
                        "speaker": "APPLICANT",
                        "content": "I chose the course for its industry links.",
                    }
                ],
            },
        )
        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.json()["question"].strip())

        empty = self.client.post(
            "/ai/interview/next", json={"visaContext": None, "messages": []}
        )
        self.assertEqual(empty.status_code, 200)
        self.assertTrue(empty.json()["question"].strip())

    def test_feedback_returns_an_integer_score_and_non_empty_feedback(self) -> None:
        payload = {
            "visaContext": CONTEXT,
            "messages": [
                {"speaker": "INTERVIEWER", "content": "Why this university?"},
                {
                    "speaker": "APPLICANT",
                    "content": (
                        "I chose King's College London because the MSc Computer "
                        "Science modules match my software engineering background "
                        "and I want to work on reliable systems after graduating."
                    ),
                },
            ],
        }
        first = self.client.post("/ai/interview/feedback", json=payload)
        self.assertEqual(first.status_code, 200)
        body = first.json()
        self.assertIsInstance(body["score"], int)
        self.assertNotIsInstance(body["score"], bool)
        self.assertGreaterEqual(body["score"], 0)
        self.assertLessEqual(body["score"], 100)
        self.assertIsInstance(body["feedback"], str)
        self.assertTrue(body["feedback"].strip())
        self.assertIn("1 answer", body["feedback"])
        self.assertIn("King's College London", body["feedback"])

        second = self.client.post("/ai/interview/feedback", json=payload)
        self.assertEqual(second.json(), body)

    def test_feedback_with_no_answers_is_zero_and_still_has_feedback(self) -> None:
        response = self.client.post(
            "/ai/interview/feedback",
            json={
                "visaContext": CONTEXT,
                "messages": [
                    {"speaker": "INTERVIEWER", "content": "Why this course?"}
                ],
            },
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["score"], 0)
        self.assertTrue(response.json()["feedback"].strip())

    def test_invalid_speaker_or_payload_returns_422(self) -> None:
        invalid_speaker = self.client.post(
            "/ai/interview/next",
            json={
                "visaContext": CONTEXT,
                "messages": [{"speaker": "HOST", "content": "Hello"}],
            },
        )
        self.assertEqual(invalid_speaker.status_code, 422)

        invalid_feedback = self.client.post(
            "/ai/interview/feedback",
            json={
                "visaContext": CONTEXT,
                "messages": [{"speaker": "OFFICER", "content": "Hello"}],
            },
        )
        self.assertEqual(invalid_feedback.status_code, 422)

        invalid_context = self.client.post(
            "/ai/interview/next",
            json={
                "visaContext": {"riskFactors": [{"category": "FUNDS"}]},
                "messages": [],
            },
        )
        self.assertEqual(invalid_context.status_code, 422)

        invalid_messages = self.client.post(
            "/ai/interview/next",
            json={"visaContext": CONTEXT, "messages": "not-a-list"},
        )
        self.assertEqual(invalid_messages.status_code, 422)

    def test_provider_mode_uses_completion_and_parses_fenced_feedback(self) -> None:
        settings = Settings(ai_api_key="test-key")

        with patch(
            "app.routers.interview.get_settings", return_value=settings
        ), patch(
            "app.routers.interview.chat_completion",
            new=AsyncMock(return_value="  Why this programme?  "),
        ):
            question = self.client.post(
                "/ai/interview/next",
                json={"visaContext": CONTEXT, "messages": []},
            )
        self.assertEqual(question.status_code, 200)
        self.assertEqual(question.json()["question"], "Why this programme?")

        fenced = '```json\n{"score": 84, "feedback": "Strong answers."}\n```'
        with patch(
            "app.routers.interview.get_settings", return_value=settings
        ), patch(
            "app.routers.interview.chat_completion",
            new=AsyncMock(return_value=fenced),
        ):
            feedback = self.client.post(
                "/ai/interview/feedback",
                json={"visaContext": CONTEXT, "messages": []},
            )
        self.assertEqual(feedback.status_code, 200)
        self.assertEqual(
            feedback.json(), {"score": 84, "feedback": "Strong answers."}
        )

    def test_provider_invalid_json_becomes_502(self) -> None:
        settings = Settings(ai_api_key="test-key")
        with patch(
            "app.routers.interview.get_settings", return_value=settings
        ), patch(
            "app.routers.interview.chat_completion",
            new=AsyncMock(return_value="not valid json"),
        ):
            response = self.client.post(
                "/ai/interview/feedback",
                json={"visaContext": CONTEXT, "messages": []},
            )
        self.assertEqual(response.status_code, 502)
        self.assertEqual(
            response.json(),
            {"detail": "The AI provider returned an unexpected response."},
        )

    def test_provider_score_is_clamped_and_blank_feedback_rejected(self) -> None:
        settings = Settings(ai_api_key="test-key")
        with patch(
            "app.routers.interview.get_settings", return_value=settings
        ), patch(
            "app.routers.interview.chat_completion",
            new=AsyncMock(
                return_value='{"score": 150, "feedback": "Detailed answers."}'
            ),
        ):
            clamped = self.client.post(
                "/ai/interview/feedback",
                json={"visaContext": CONTEXT, "messages": []},
            )
        self.assertEqual(clamped.status_code, 200)
        self.assertEqual(clamped.json()["score"], 100)

        with patch(
            "app.routers.interview.get_settings", return_value=settings
        ), patch(
            "app.routers.interview.chat_completion",
            new=AsyncMock(return_value='{"score": 70, "feedback": "   "}'),
        ):
            blank = self.client.post(
                "/ai/interview/feedback",
                json={"visaContext": CONTEXT, "messages": []},
            )
        self.assertEqual(blank.status_code, 502)


if __name__ == "__main__":
    unittest.main()
