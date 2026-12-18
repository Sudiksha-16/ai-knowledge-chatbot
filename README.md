# AI Knowledge Chatbot (RAG, Conversation Memory, Rate Limiting & Token/Cost Controls)

An internal company knowledge chatbot built with **Java 17**, **Spring Boot 3**, **Spring Data MongoDB**, **MongoDB Atlas Vector Search**, **OpenAI API**, **Bucket4j**, and **React.js**.

---

## 1. Project Overview

Employees can ask questions about internal company policies (benefits, expenses, IT support, leave, security awareness, business travel, and work-from-home). The backend retrieves relevant policy chunks from MongoDB Atlas using vector similarity search, enforces strict grounding instructions to prevent hallucinations, manages multi-turn conversation memory, tracks token usage and estimated costs, enforces per-user daily budgets, and applies Bucket4j rate limiting.

## 2. Technology Stack

- **Frontend**: React 18, Vite, Axios, HTML, CSS (`frontend/`)
- **Backend**: Java 17, Spring Boot 3.3.5, Spring Web, Spring Data MongoDB, Maven (`backend/`)
- **Database & Vector Search**: MongoDB Atlas + MongoDB Atlas Vector Search (`$vectorSearch`)
- **AI / Embeddings**: OpenAI Chat Completions API + OpenAI Embeddings API (configurable models)
- **Token Counting**: `jtokkit` (OpenAI-compatible BPE tokenizer) + provider-reported usage reconciliation
- **Rate Limiting**: Bucket4j (`8.10.1`)
- **Testing**: JUnit 5, Spring Boot Test, Mockito, MockMvc

## 3. System Architecture

See [docs/architecture.md](docs/architecture.md) for the full diagram and component breakdown.

1. `POST /api/chat` receives the user question and optional `conversationId` / `mode`.
2. `RateLimitService` checks the per-user/IP Bucket4j token bucket (default: 10 req/min -> HTTP `429`).
3. `ConversationService` and `ConversationMemoryService` load the recent-message window (5 exchanges) and rolling summary of older turns within `max-history-tokens` (`1200`).
4. `RetrievalService` normalizes the query, resolves follow-up references, generates the query embedding via `OpenAiEmbeddingService`, queries MongoDB Atlas `$vectorSearch` (`VectorSearchService`), and deduplicates/filters chunks (`ContextFilter`).
5. `PromptBuilder` builds a strictly grounded prompt within `max-input-tokens` (`4000`).
6. `BudgetService` performs a thread-safe preflight check on daily token and cost budgets before calling the LLM (HTTP `403` when exceeded).
7. `OpenAiLLMService` calls OpenAI with `max-output-tokens` (`500`).
8. `TokenTrackingService`, `CostCalculationService`, and `UsageService` record actual usage without double-counting context/history tokens, persist messages (without embeddings), and update `daily_usage`.

## 4. Prerequisites

- **Java 17+** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- **Node.js 18+** and **npm** (`node -v`, `npm -v`)
- **MongoDB Atlas** cluster (free M0 tier supported)
- **OpenAI API key**

## 5. MongoDB Atlas Setup

1. Create a MongoDB Atlas cluster and database named `knowledge_chatbot`.
2. Create a database user with read/write permissions and allow your IP address in **Network Access**.
3. Copy your connection string (`mongodb+srv://<username>:<password>@<cluster-url>/knowledge_chatbot?retryWrites=true&w=majority`).

## 6. MongoDB Vector Search Index Setup

In MongoDB Atlas, go to **Atlas Search -> Create Search Index -> JSON Editor** on collection `knowledge_chunks` in database `knowledge_chatbot`, name the index `knowledge_chunks_vector_index` (matching `MONGODB_VECTOR_INDEX_NAME`), and use the definition in [backend/src/main/resources/atlas-vector-index.json](backend/src/main/resources/atlas-vector-index.json):

```json
{
  "fields": [
    {
      "type": "vector",
      "path": "embedding",
      "numDimensions": 1536,
      "similarity": "cosine"
    },
    {
      "type": "filter",
      "path": "documentName"
    }
  ]
}
```

> Ensure `numDimensions` matches your configured `OPENAI_EMBEDDING_MODEL` (for example, `1536` for `text-embedding-3-small`, `3072` for `text-embedding-3-large`).

## 7. Environment Variable Setup (Windows PowerShell)

Copy `.env.example` files in `backend/` and `frontend/`, then export environment variables in PowerShell before running the backend:

```powershell
Copy-Item backend\.env.example backend\.env
Copy-Item frontend\.env.example frontend\.env

$env:MONGODB_URI = "mongodb+srv://<username>:<password>@<cluster-url>/knowledge_chatbot?retryWrites=true&w=majority"
$env:OPENAI_API_KEY = "sk-..."
$env:OPENAI_MODEL = "gpt-4o-mini"
$env:OPENAI_EMBEDDING_MODEL = "text-embedding-3-small"
$env:AI_PRICING_CURRENCY = "INR"
$env:AI_INPUT_COST_PER_1K = "0.0125"
$env:AI_OUTPUT_COST_PER_1K = "0.0500"
```

> **Pricing Note**: `application.yml` defaults `input-cost-per-1k-tokens` and `output-cost-per-1k-tokens` to `0.0`. Configure your selected model's actual rates before evaluating cost reports.

## 8. Running the Backend (Windows PowerShell)

```powershell
cd backend
mvn spring-boot:run
```

On startup (`ai.ingestion.run-on-startup=true`), `DocumentIngestionService` loads the 7 files from `../knowledge-base`, checks SHA-256 `contentHash` to avoid duplicate ingestion, chunks them, generates embeddings, and stores them in `knowledge_chunks`. You can also trigger ingestion manually via `POST /api/ingest`.

## 9. Running the Frontend (Windows PowerShell)

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api/*` requests to `http://localhost:8080`.

## 10. REST API Endpoints

See [docs/api-examples.md](docs/api-examples.md) for PowerShell request examples:

- `POST /api/chat` — Submit a question (`BASELINE` or `OPTIMIZED` mode)
- `POST /api/conversations` — Create a new conversation
- `GET /api/conversations` — List conversations for the active user
- `GET /api/conversations/{id}` — Retrieve conversation details and ordered messages
- `DELETE /api/conversations/{id}` — Delete/clear a conversation and its messages
- `GET /api/usage` — Retrieve aggregated usage, cost, blocked counts, and daily budget consumption
- `GET /api/health` — Database ping and ingested chunk count
- `POST /api/ingest` — Idempotent ingestion of the 7 policy documents
- `POST /api/experiments/compare` — Run Baseline vs Optimized benchmark suite

## 11. Token Tracking, Cost, Budgets & Rate Limiting

- **Token Tracking**: `inputTokens`, `contextTokens`, `historyTokens`, `outputTokens`, and `totalTokens` (`inputTokens + outputTokens` — context and history are components of `inputTokens` and are never double-counted). Provider-reported `usage` is used when returned; local `jtokkit` counts are marked `estimated: true`.
- **Cost Calculation**: `Input Cost = (inputTokens / 1000) * inputRate`, `Output Cost = (outputTokens / 1000) * outputRate`, `Total Chat Cost = Input Cost + Output Cost`. Embedding API tokens and cost during ingestion are tracked separately in `IngestionResponse` (`embeddingTokens`, `estimatedEmbeddingCost`).
- **Daily Budgets**: `BudgetService` checks `max-daily-tokens-per-user` (`10000`) and `max-daily-cost-per-user` (`0.10`) under a per-user `ReentrantLock` before calling the LLM, blocking with HTTP `403` and recording `BLOCKED_BUDGET` in `usage_records`.
- **Rate Limiting**: `RateLimitService` uses Bucket4j (`requests-per-minute: 10`) keyed by user or client IP, returning HTTP `429` with `Retry-After` and recording `BLOCKED_RATE_LIMIT` independently of daily budgets.

## 12. Testing

Run the automated unit & controller test suite (uses mocks; no API key or MongoDB required):

```powershell
cd backend
mvn test
```

Run the optional live MongoDB Atlas + OpenAI integration test:

```powershell
cd backend
mvn test -Dgroups=integration
```

## 13. Baseline vs Optimized Experiment

See [docs/optimization-results.md](docs/optimization-results.md) for the configuration matrix, execution command, pending results table, and answer-quality trade-offs.

## 14. Design Decisions & Limitations

- **User Identification**: Uses Spring `Principal` or an optional trusted upstream header (`APP_TRUST_UPSTREAM_USER_HEADER=true`), falling back to `demo-user` and client IP for local demonstration. A production deployment should place an authenticated API gateway in front of this service.
- **Single-Instance Budget Lock**: `BudgetService` serializes concurrent same-user requests with a per-user `ReentrantLock`. Multi-replica production deployments should back this with MongoDB multi-document transactions or a distributed lock.
- **Deterministic Conversation Summary**: Older turns beyond the 5-exchange window are summarized deterministically by `ConversationSummaryService` instead of issuing an extra LLM summarization call, keeping token costs predictable and avoiding summary hallucinations.
