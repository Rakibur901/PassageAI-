-- Prepare Neon PostgreSQL pgvector-backed RAG store for official study-abroad
-- guidance. Uses safe conditional DDL so it succeeds on Neon Postgres (with
-- pgvector available) and on vanilla Postgres instances without pgvector.

CREATE TABLE IF NOT EXISTS knowledge_chunks (
    chunk_key       VARCHAR(120) PRIMARY KEY,
    country         VARCHAR(80)  NOT NULL,
    category        VARCHAR(40)  NOT NULL,
    title           VARCHAR(200) NOT NULL,
    authority       VARCHAR(200) NOT NULL,
    source_url      VARCHAR(500) NOT NULL,
    snippet         TEXT         NOT NULL,
    embedding_json  JSONB,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_country_category
    ON knowledge_chunks (country, category);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_available_extensions WHERE name = 'vector') THEN
        CREATE EXTENSION IF NOT EXISTS vector;
        IF NOT EXISTS (
            SELECT 1
            FROM information_schema.columns
            WHERE table_name = 'knowledge_chunks'
              AND column_name = 'embedding'
        ) THEN
            EXECUTE 'ALTER TABLE knowledge_chunks ADD COLUMN embedding vector(768)';
        END IF;
        EXECUTE 'CREATE INDEX IF NOT EXISTS idx_knowledge_chunks_embedding ON knowledge_chunks USING hnsw (embedding vector_cosine_ops)';
    END IF;
END
$$;
