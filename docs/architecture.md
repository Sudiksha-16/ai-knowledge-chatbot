# System Architecture

## Logical Request Flow

```
User (React Frontend)
  │
  ▼
Spring Boot REST API (/api/chat)
  │
  ├──▶ RateLimitService (Bucket4j: 10 req/min per user/IP) ──[exceeded]──▶ HTTP 429 + usage_records (BLOCKED_RATE_LIMIT)
  │
  ├──▶ ConversationService & ConversationMemoryService (recent window + summary)
  │
  ├──▶ RetrievalService
  │      ├── Query normalization + follow-up resolution
  │      ├── OpenAiEmbeddingService (/v1/embeddings)
  │      ├── VectorSearchService (MongoDB Atlas $vectorSearch on knowledge_chunks)
  │      └── ContextFilter (similarity filter, exact/Jaccard dedup, top-K, token budget)
  │
  ├──▶ PromptBuilder (strict grounding instructions + context + memory + max-input-tokens)
  │
  ├──▶ BudgetService (per-user ReentrantLock + daily_usage preflight check) ──[exceeded]──▶ HTTP 403 + usage_records (BLOCKED_BUDGET)
  │
  ├──▶ OpenAiLLMService (/v1/chat/completions with max-output-tokens)
  │
  ├──▶ TokenTrackingService & CostCalculationService
  │
  └──▶ Persistence & Response
         ├── messages (no embedding vectors stored)
         ├── conversations (rolling summary updated)
         ├── usage_records & daily_usage
         └── JSON Response (answer, sources, mode, usage)
```

## Key Components

- **Ingestion (`DocumentLoader`, `DocumentChunker`, `DocumentIngestionService`)**: Loads the 7 policy `.txt` files from `knowledge-base/`, computes SHA-256 content hashes to skip unchanged files, splits documents into token-bounded chunks preserving policy rules, generates embeddings via OpenAI, and stores documents in MongoDB `knowledge_chunks`.
- **Vector Search (`VectorSearchService`)**: Executes `$vectorSearch` cosine similarity aggregation against the MongoDB Atlas vector index (`knowledge_chunks_vector_index`).
- **Context Filtering (`ContextFilter`)**: Filters chunks below `min-similarity`, removes exact and high-overlap duplicates (Jaccard >= 0.70), caps at `max-context-chunks` (5), and stays within the remaining input token budget.
- **Conversation Memory (`ConversationMemoryService`, `ConversationSummaryService`)**: Retains the latest 5 user/assistant exchanges (`recent-exchanges: 5`), summarizes older turns deterministically without inventing policy facts, and enforces `max-history-tokens: 1200`.
- **Cost & Budgets (`CostCalculationService`, `BudgetService`)**: Computes chat cost from configurable `ai.pricing.*` rates, tracks embedding costs separately on ingestion, and enforces `max-daily-tokens-per-user` and `max-daily-cost-per-user` before calling the LLM.
- **Rate Limiting (`RateLimitService`)**: Uses Bucket4j token buckets per user or client IP independently of daily budgets.
