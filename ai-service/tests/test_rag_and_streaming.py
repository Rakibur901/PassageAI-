"""Tests for RAG retrieval/citations and SSE document streaming."""

import json
import unittest

from fastapi.testclient import TestClient

from app.main import app
from app.rag import cosine_similarity, retrieve_citations_sync


class RagAndStreamingTests(unittest.TestCase):
    def setUp(self) -> None:
        self.client = TestClient(app)

    def test_lexical_rag_returns_germany_citations(self) -> None:
        hits = retrieve_citations_sync(
            "Germany student visa blocked account Sperrkonto",
            country="Germany",
            top_k=3,
        )
        self.assertGreaterEqual(len(hits), 1)
        self.assertEqual(hits[0].country, "Germany")
        self.assertTrue(hits[0].url.startswith("https://"))

    def test_cosine_similarity_handles_basic_vectors(self) -> None:
        self.assertAlmostEqual(cosine_similarity([1.0, 0.0], [1.0, 0.0]), 1.0, places=5)
        self.assertAlmostEqual(cosine_similarity([1.0, 0.0], [0.0, 1.0]), 0.0, places=5)
        self.assertEqual(cosine_similarity([], []), 0.0)

    def test_rag_query_endpoint_returns_citations_offline(self) -> None:
        resp = self.client.post(
            "/ai/rag/query",
            json={"question": "What do I need for a UK student visa?", "country": "United Kingdom"},
        )
        self.assertEqual(resp.status_code, 200)
        body = resp.json()
        self.assertIn("answer", body)
        self.assertGreaterEqual(len(body["citations"]), 1)
        self.assertEqual(body["citations"][0]["country"], "United Kingdom")
        self.assertIn(body["retrievalMethod"], ("lexical", "vector"))

    def test_document_stream_emits_citations_deltas_and_done(self) -> None:
        resp = self.client.post(
            "/ai/documents/generate/stream",
            json={
                "documentType": "SOP",
                "profile": {
                    "fullName": "Ayesha Rahman",
                    "targetCountry": "Germany",
                    "targetDegreeLevel": "MASTER",
                    "targetField": "Computer Science",
                },
            },
        )
        self.assertEqual(resp.status_code, 200)
        self.assertIn("text/event-stream", resp.headers["content-type"])
        raw = resp.text
        self.assertIn("event: citations", raw)
        self.assertIn("event: delta", raw)
        self.assertIn("event: done", raw)
        # Ensure done frame contains valid JSON with full content
        done_chunk = raw.split("event: done\ndata: ", 1)[1].split("\n\n", 1)[0]
        done_payload = json.loads(done_chunk)
        self.assertTrue(done_payload["content"].strip())
        self.assertGreaterEqual(len(done_payload["citations"]), 1)


if __name__ == "__main__":
    unittest.main()
