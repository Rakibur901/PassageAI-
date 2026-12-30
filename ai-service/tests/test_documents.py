import os
import unittest
from unittest.mock import patch

from fastapi.testclient import TestClient

from app.main import app

DOCUMENT_TYPES = ["SOP", "COVER_LETTER", "MOTIVATION_LETTER", "OTHER"]


def valid_payload(document_type="SOP"):
    return {
        "documentType": document_type,
        "profile": {
            "fullName": "Ayesha Rahman",
            "nationality": "Bangladesh",
            "countryOfResidence": "Bangladesh",
            "targetCountry": "United Kingdom",
            "targetDegreeLevel": "MASTER",
            "targetField": "Computer Science",
            "intendedIntake": "Fall 2027",
            "educations": [
                {
                    "institution": "BRAC University",
                    "degreeLevel": "BACHELOR",
                    "fieldOfStudy": "Computer Science",
                    "country": "Bangladesh",
                    "startDate": "2018-01-01",
                    "endDate": "2022-05-01",
                    "gpa": 3.8,
                    "gradingScale": 4.0,
                }
            ],
            "workExperiences": [
                {
                    "employer": "Acme Ltd",
                    "jobTitle": "Software Engineer",
                    "startDate": "2022-06-01",
                    "endDate": None,
                    "current": True,
                    "description": "Built web applications.",
                }
            ],
            "languageTests": [
                {
                    "testType": "IELTS",
                    "overallScore": 7.5,
                    "testDate": "2025-02-01",
                    "expiryDate": "2027-02-01",
                }
            ],
        },
        "application": {
            "universityName": "King's College London",
            "programName": "MSc Computer Science",
            "country": "United Kingdom",
            "targetIntake": "Fall 2027",
        },
        "extraNotes": "Mention my interest in distributed systems.",
    }


class DocumentsRouterTest(unittest.TestCase):
    def setUp(self):
        self.env_patch = patch.dict(os.environ, {"AI_API_KEY": ""}, clear=False)
        self.env_patch.start()
        self.client = TestClient(app)

    def tearDown(self):
        self.env_patch.stop()

    def test_health_and_generate_route_are_registered(self):
        self.assertEqual(self.client.get("/health").status_code, 200)
        paths = self.client.get("/openapi.json").json()["paths"]
        self.assertIn("/ai/documents/generate", paths)

    def test_valid_sop_request_returns_non_empty_content_with_target_names(self):
        response = self.client.post(
            "/ai/documents/generate", json=valid_payload("SOP")
        )

        self.assertEqual(response.status_code, 200)
        content = response.json()["content"]
        self.assertTrue(content.strip())
        self.assertIn("King's College London", content)
        self.assertIn("MSc Computer Science", content)
        self.assertIn("Ayesha Rahman", content)
        self.assertIn("distributed systems", content)

    def test_every_document_type_works_with_a_distinct_header(self):
        first_lines = []
        for document_type in DOCUMENT_TYPES:
            response = self.client.post(
                "/ai/documents/generate",
                json=valid_payload(document_type),
            )
            self.assertEqual(response.status_code, 200, document_type)
            content = response.json()["content"]
            self.assertTrue(content.strip(), document_type)
            self.assertIn("King's College London", content)
            self.assertIn("MSc Computer Science", content)
            first_lines.append(content.splitlines()[0])

        self.assertEqual(len(set(first_lines)), len(DOCUMENT_TYPES))

    def test_invalid_document_type_returns_422(self):
        payload = valid_payload("SOP")
        payload["documentType"] = "ESSAY"

        response = self.client.post("/ai/documents/generate", json=payload)

        self.assertEqual(response.status_code, 422)

    def test_missing_document_type_returns_422(self):
        payload = valid_payload("SOP")
        del payload["documentType"]

        response = self.client.post("/ai/documents/generate", json=payload)

        self.assertEqual(response.status_code, 422)

    def test_missing_profile_returns_422(self):
        payload = valid_payload("SOP")
        del payload["profile"]

        response = self.client.post("/ai/documents/generate", json=payload)

        self.assertEqual(response.status_code, 422)

    def test_review_returns_rubric_scores_and_feedback(self):
        essay = (
            "During my BSc in Computer Science, I maintained a 3.82 GPA and built two "
            "production APIs serving 12000 students.\n\n"
            "This experience motivated me to apply for the MSc Computer Science program "
            "at King's College London.\n\n"
            "After graduating, I aim to design reliable distributed systems for public "
            "health infrastructure across South Asia."
        )
        response = self.client.post(
            "/ai/documents/review",
            json={
                "documentType": "SOP",
                "content": essay,
                "targetUniversity": "King's College London",
                "targetProgram": "MSc Computer Science",
            },
        )
        self.assertEqual(response.status_code, 200)
        body = response.json()
        self.assertTrue(0 <= body["overallScore"] <= 100)
        self.assertTrue(body["strengths"])
        self.assertTrue(body["improvements"])
        self.assertGreater(body["wordCount"], 40)

    def test_review_rejects_short_text(self):
        response = self.client.post(
            "/ai/documents/review",
            json={"documentType": "SOP", "content": "Too short"},
        )
        self.assertEqual(response.status_code, 422)


if __name__ == "__main__":
    unittest.main()
