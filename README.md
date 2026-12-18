
# AI Knowledge Chatbot with RAG, Conversation Memory & Cost Controls

## Overview

An AI-powered knowledge chatbot built using Java, Spring Boot, React, MongoDB Atlas, and OpenAI.

The chatbot answers questions based on fictional company policy documents using Retrieval-Augmented Generation (RAG). It retrieves relevant information from the knowledge base and generates context-aware answers with source references.

The application also implements conversation memory, token optimization, LLM cost estimation, daily usage budgets, and rate limiting.

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming |
| Spring Boot 3.3.5 | Backend framework |
| React | Frontend |
| MongoDB Atlas | Database and vector storage |
| MongoDB Atlas Vector Search | Semantic retrieval |
| OpenAI GPT-4o-mini | Language model |
| text-embedding-3-small | Embedding model |
| Bucket4j | Rate limiting |
| JUnit 5 | Backend testing |
| Maven | Build and dependency management |

## Features

- **RAG-based Question Answering:** Answers questions using retrieved company policy information.
- **Document Ingestion:** Loads policy documents, splits them into chunks, and generates embeddings.
- **Vector Search:** Retrieves semantically relevant document chunks using MongoDB Atlas Vector Search.
- **Source References:** Returns source filenames with generated answers.
- **Hallucination Control:** Provides a fallback response when information is unavailable in the knowledge base.
- **Conversation Memory:** Maintains recent conversation context across multiple messages.
- **Token Optimization:** Controls input, output, retrieved-context, and conversation-history tokens.
- **Cost Estimation:** Calculates estimated LLM costs using configurable pricing.
- **Daily Usage Budgets:** Restricts requests when configured daily token or cost budgets are exceeded.
- **Rate Limiting:** Limits excessive requests using Bucket4j.
- **Usage Dashboard:** Displays token consumption, estimated costs, request counts, and blocked requests.
- **Baseline vs Optimized Modes:** Supports comparison of token usage and estimated costs.

## RAG Architecture

The chatbot follows this pipeline:

1. Load company policy documents.
2. Split documents into smaller chunks.
3. Generate embeddings using `text-embedding-3-small`.
4. Store text chunks, embeddings, and metadata in MongoDB Atlas.
5. Convert the user's question into an embedding.
6. Retrieve relevant chunks using vector similarity search.
7. Filter irrelevant, duplicate, and overlapping chunks.
8. Combine retrieved context with controlled conversation history.
9. Construct a prompt and send it to GPT-4o-mini.
10. Return the generated answer with source references and token usage.

## Token Optimization

The application supports two modes:

### Baseline Mode
- Larger retrieval context.
- Larger conversation-history window.
- Less aggressive context filtering.

### Optimized Mode
- Limited retrieved context chunks.
- Duplicate and overlapping chunk removal.
- Controlled conversation-history window.
- Configurable input and output token limits.
- Context and history trimming.

These optimizations aim to reduce unnecessary token consumption while maintaining answer relevance.

## Cost and Usage Controls

The application tracks:

- Input tokens
- Retrieved-context tokens
- Conversation-history tokens
- Output tokens
- Total tokens
- Estimated LLM cost

Pricing is configurable rather than hard-coded.

Daily token and cost budgets are maintained per user. When a configured budget is exceeded, the application blocks the LLM request and records the blocked request.

## API

| Endpoint | Method | Description |
|---|---|---|
| `/api/usage` | GET | Retrieves usage statistics |

Chat and conversation endpoints are available in the backend implementation.

## Configuration

Example token configuration:

```yaml
ai:
  max-input-tokens: 4000
  max-output-tokens: 500
  max-context-chunks: 5
  max-history-tokens: 1200
```

Example budget configuration:

```yaml
ai:
  budget:
    max-daily-tokens-per-user: 10000
    max-daily-cost-per-user: 0.10
```

API keys and database credentials are supplied through environment variables. Sensitive credentials should never be committed to GitHub.

## Project Setup

### Prerequisites

- Java 17 or later
- Maven
- Node.js and npm
- MongoDB Atlas account
- OpenAI API key

### Backend Setup

```bash
cd backend
mvn spring-boot:run
```

Backend runs at:

`http://localhost:8080`

### Frontend Setup

Open another terminal:

```bash
cd frontend
npm install
npm run dev
```

Frontend runs at:

`http://localhost:5173`

Configure the required environment variables before starting the application.

## Testing

JUnit 5 is used for backend testing.

Run tests using:

```bash
mvn test
```

Testing areas include:

- RAG retrieval
- Known-answer responses
- Unsupported-question handling
- Token limits
- Cost calculation and budget enforcement
- Rate limiting
- Conversation memory
- Controller and service logic

## Optimization Experiment

Baseline and Optimized modes can be compared using the application's comparison functionality.

Record the measured results below after running the experiment.

| Metric | Baseline | Optimized |
|---|---:|---:|
| Average input tokens | TBD | TBD |
| Average output tokens | TBD | TBD |
| Average total tokens | TBD | TBD |
| Average estimated cost/request | TBD | TBD |

The experiment is intended to evaluate token reduction, cost savings, and answer-quality trade-offs.

## Knowledge Base

The chatbot uses the following fictional company policy documents:

- Employee Benefits Policy
- Employee Expense Policy
- IT Support Policy
- Employee Leave Policy
- Security Awareness Policy
- Business Travel Policy
- Work From Home Policy

## Future Improvements

- Redis-based distributed rate limiting.
- Improved conversation summarization.
- Advanced retrieval evaluation.
- Authentication and user-specific access controls.
- Additional integration tests.

---

**Project:** AI Knowledge Chatbot with RAG, Conversation Memory, Rate Limiting & Token/Cost Controls
