-- Deterministic, fictional and explicitly unverified. Never expose as trusted data.
INSERT INTO countries (id, country_code, name) VALUES
    ('00000000-0000-4000-8000-000000000001', 'BD', 'Bangladesh'),
    ('00000000-0000-4000-8000-000000000002', 'CA', 'Canada');

INSERT INTO reference_sources
    (id, base_url, name, organization, source_type, review_interval_days, active)
VALUES
    ('00000000-0000-4000-8000-000000000003',
     'https://passageai-demo.invalid/', 'DEMO ONLY - not an official source',
     'Fictional fixture', 'DEMO', 30, FALSE);

INSERT INTO source_snapshots
    (id, source_id, canonical_url, retrieved_at, content_hash, verification_status)
VALUES
    ('00000000-0000-4000-8000-000000000004',
     '00000000-0000-4000-8000-000000000003',
     'https://passageai-demo.invalid/unverified-fixture',
     '2026-11-17T00:00:00Z',
     '0000000000000000000000000000000000000000000000000000000000000000', 'PENDING');
