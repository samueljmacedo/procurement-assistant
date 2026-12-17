# Architecture Decision Records (ADRs)

An ADR records a choice where a reasonable engineer could have picked differently.
Write it so someone reading it in a year (or an interviewer) understands *why*, not only *what*.
ADRs are not edited later: if a decision changes, write a new ADR that supersedes the old one.

## Template

```
## ADR-NNN: <short title naming the choice, e.g. "Use Spring AI for LLM integration">
Date: YYYY-MM-DD · Status: Accepted | Superseded by ADR-XXX

### Context
What problem are we solving, and what forces/constraints apply?
(requirements, budget, hardware, team skills, deadlines). No solution here yet.

### Decision
What did we choose, and the main reasons why? Start with "We will ...".

### Alternatives
What other options were seriously considered, and why was each rejected?
(at least one; "do nothing" or "build it ourselves" count)

### Consequences
What follows from this choice, good and bad?
What becomes easier, what becomes harder, what new work or risk do we accept,
and what would make us revisit it?

Copy:
## ADR-0XX:
Date: YYYY-MM-DD · Status: Accepted | Superseded by ADR-XXX
### Context
### Decision
### Alternatives
### Consequences
```

## ADR-001: Use Spring AI for LLM integration
Date: 2026-12-12 · Status: Accepted
### Context
I need a Java framework to call LLMs and embedding models and to store and search vectors, in a Spring Boot app
### Decision
We will use Spring AI 2.x ib Spring Boot 4. The similiary of Spring AI to Springboot will be easier on my learning curve.
### Alternatives
Either LangChain4J (has more features but it's not Spring-native) or direct HTTP 
(full control, but would need to build the vectore store integration, tool calling, etc) calls to Ollama
### Consequences
LangChain4j has more building blocks, so the functionalities of Spring AI can be limited but it's usable for now

## ADR-002: Choice of LLM models
Date: 2026-12-12 · Status: Accepted
### Context
I need an embedding model and a chat model. The corpus is in Portuguese, trying to reduce costs with no API keys and 
I have a 16 GB GPU.
### Decision
Running local models via Ollama (bge-m3 + qwen3). 
The model bge-m3 (1024 dimensions, normalized, vector length: 1,00000031806553) supports many languages including Portuguese, 
which is the main focus, besides being free, no API keys needed and data stay on the machine.
My GPU runs through Vulkan in Ollama's Backend.
Chat model: qwen3:8b.
### Alternatives
The model mxbai-embed-large is the default Ollama embedding model in Spring AI's config but it's english focused.
The model embeddinggemma has only 768 dimensions.
### Consequences
For a local project the Ollama model will suffice for now, in the future when we move to the cloud we might struggle 
to run it cheaply. People that dont have a GPU might struggle to run the project.
Local models follow "answer only from sources" less reliably.
Changing the embedding model means re-embedding every chunk, so model versions must be pinned.

## ADR-003: Running ollama separately from docker
Date: 2026-12-12 · Status: Accepted
### Context
Ollama needs GPU access to have a reasonable performance, but if put on docker it will
only have access to GPU or NVIDIA GPU's
### Decision
Running Ollana native on Windows while Postgres runs in Docker.
I have Intel Arc A770 GPU that is not visible to Docker because it runs on WSL, so get the most out of Ollama the
best decision was to split the project. Only NVIDIA GPU's are passthrough Docker Desktop.
### Alternatives
The alternative is to run Ollama inside docker, but it would use only the CPU.
### Consequences
Running the project will require the user to have Ollama installed on PC using specific models. 
Meanwhile in GitHub Actions, Ollama will have to run in a container on the CPU.
A containerized backedn will reach ollama on `host.docker.internal:11434` which needs to be described in the README

## ADR-004: Use of pg18
Date: 2026-12-15 · Status: Accepted
### Context
Production will be RDS and it runs up to Postgres 18.
Data files aren't compatible across major versions; floating tags like pg18 can change on the next pull.
### Decision
We will pin pgvector/pgvector:1.0.0-pg18 locally to match the newest major version RDS supports.
### Alternatives
Use pg19 but then later move to a different version in production that supports RDS.
Or use pg17 that is included in most tutorials.
### Consequences
The choice to use pg18 will avoid future unnecessary migrations and possible usage of 
features that would exist in dev but not in production

## ADR-005: Use PostgreSQL + pgvector as the vector store
Date: 2026-12-15 · Status: Accepted
### Context
Choice of database for a vector store
### Decision
Using PostgreSQL + pgvector to unify a relational data and vectors, besides being a technology I already know.
RDS will support and no extra service needed.
### Alternatives
A dedicated vector database (Qdrant, Pinecone, Weaviate), OpenSearch, Chroma.
### Consequences
Fine up to millions of vectors, but at very large scale a dedicated engine can be faster;
HNSW indexes use a lot of memory, and we tune them yourself.


## ADR-006: Flyway owns the database schema
Date: 2026-12-15 · Status: Accepted
### Context
Choose which to let PgVectorStore own the schema or not. The schema must be versioned and reviewed in Git, local, CI and RDS,
besides having to be able to change over time.
### Decision
Flyway will be used to manage the schemas.
### Alternatives
Let PgVectorStore do it by default, but we would lose control over the data: DDL is fixed, random index name
and the app's database user would need permission to create extensions at runtime.
### Consequences
The usage of Flyway will let the schema be the same in local, CI and RDS.
With more control and reliability. We must keep the table compatible with PgVectorStore's 
column contract by hand, so a Spring AI upgrade that changes the expected columns would break us. 
Check the release notes when upgrading. And CREATE EXTENSION on RDS needs an rds_superuser, so the migration's user needs that privilege.

## ADR-007: Choosing how to build integration tests
Date: 2026-12-17 · Status: Accepted
### Context
Integration tests need a real Postgres + pgvector and real embeddings, and must run the same locally and in CI
### Decision
The test database will start by its own throwaway Postgres from the same pgvector/pgvector:1.0.0-pg18 image using Testcontainers.
We will have a clean database every run and tests will run on any machine.
Ollama for testing will sit inside the container but only using CPU, as it can't reach my Intel GPU.
### Alternatives
Using the same database of docker-compose which would mix the real data and testing.
Using a fake EmbeddingModel, but we can't test what comes first because the vectors carry no meaning.
### Consequences
We are accepting the cost of having slower tests, a first-run download of the model and running on CPU only, so
we can run it independently and universally.
Models are re-downloaded on every run; revisit with image caching when CI is set up