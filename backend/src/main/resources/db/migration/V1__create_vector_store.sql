CREATE EXTENSION IF NOT EXISTS vector;
CREATE TABLE vector_store (
    id uuid PRIMARY KEY,
    content text NOT NULL,
    metadata jsonb,
    embedding vector(1024) NOT NULL
    );
CREATE INDEX idx_vector_store_embedding_hnsw ON vector_store USING hnsw (embedding vector_cosine_ops);