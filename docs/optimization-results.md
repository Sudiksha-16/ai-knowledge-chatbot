# Baseline vs Optimized Experiment

## Execution Modes

| Setting | Baseline Mode | Optimized Mode |
|---|---|---|
| Top-K Retrieved Chunks | `12` | `5` |
| Max Context Chunks | `12` | `5` |
| Chunk Deduplication & Overlap Filtering | Disabled | Enabled (exact + Jaccard >= `0.70`, `min-similarity: 0.25`) |
| Recent-Message Window | `20` exchanges (40 messages) | `5` exchanges (10 messages) |
| Older-Turn Summarization | Disabled | Enabled (deterministic summary) |
| Max History Tokens | `2500` | `1200` |
| Max Input Tokens | `8000` | `4000` |
| Max Output Tokens | `800` | `500` |

## How to Run the Experiment

1. Ensure MongoDB Atlas (`MONGODB_URI`), the Atlas Vector Search index (`knowledge_chunks_vector_index`), and `OPENAI_API_KEY` are configured, plus non-zero `AI_INPUT_COST_PER_1K` and `AI_OUTPUT_COST_PER_1K`.
2. Start the backend and verify `/api/health` shows `knowledgeBaseChunks > 0`.
3. Execute the comparison endpoint (or click **Run Comparison** in the React Usage Dashboard):

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/experiments/compare" -Method Post
```

## Results Table (Pending Live Execution)

> **Status: Pending live execution.** Live OpenAI API and MongoDB Atlas credentials are not present in this build environment, so measured live metrics are left pending rather than fabricated. Run `POST /api/experiments/compare` after configuring your credentials and fill in the observed values below.

| Metric | Baseline | Optimized | Reduction |
|---|---:|---:|---:|
| Average input tokens | Pending | Pending | Pending |
| Average output tokens | Pending | Pending | Pending |
| Average total tokens | Pending | Pending | Pending |
| Average cost per request | Pending | Pending | Pending |

## Expected Quality & Cost Trade-offs

- **Token & Cost Reduction**: Optimized mode reduces prompt bloat by capping top-K chunks at 5, removing duplicate/overlapping policy excerpts, limiting raw history to 5 recent exchanges, and summarizing older turns.
- **Potential Quality Trade-offs**: Aggressive `min-similarity` filtering or smaller `top-k` can occasionally omit secondary policy rules when a question spans multiple documents (for example, travel vs general expense reimbursement deadlines). Similarly, older-turn summarization condenses exact phrasing from turns older than 5 exchanges, trading verbatim recall of distant turns for bounded token cost.
