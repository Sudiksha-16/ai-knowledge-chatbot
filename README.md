
# AI Knowledge Chatbot with RAG, Conversation Memory, Rate Limiting & Token/Cost Controls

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

- **RAG-based Question Answering:** Answers questions using relevant information retrieved from company policy documents.
- **Document Ingestion:** Loads policy documents, splits them into chunks, and generates embeddings.
- **Vector Search:** Retrieves semantically relevant document chunks using MongoDB Atlas Vector Search.
- **Source References:** Returns source filenames with generated answers.
- **Hallucination Control:** Provides a fallback response when information is unavailable in the knowledge base.
- **Conversation Memory:** Maintains recent conversation context across multiple messages.
- **Token Optimization:** Controls input, output, retrieved-context, and conversation-history tokens.
- **Cost Estimation:** Calculates estimated LLM costs using configurable pricing.
- **Daily Usage Budgets:** Blocks additional LLM requests when configured daily token or cost budgets are exceeded.
- **Rate Limiting:** Limits excessive requests using Bucket4j.
- **Usage Dashboard:** Displays token consumption, estimated costs, request counts, and blocked requests.
- **Baseline vs Optimized Modes:** Supports comparison of token usage and estimated costs.

## System Architecture

The application follows a layered architecture:

- **Frontend:** React interface for submitting questions and viewing chatbot responses and usage information.
- **Controller Layer:** Handles incoming REST API requests.
- **Service Layer:** Implements chatbot logic, RAG processing, memory management, token tracking, cost calculation, and rate limiting.
- **Database Layer:** Stores conversations, usage information, document chunks, and embeddings.
- **LLM Integration:** Communicates with OpenAI to generate answers.

## RAG Pipeline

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

## Conversation Memory

The application maintains recent conversation context to support multi-turn interactions.

Instead of sending the entire conversation history with every request, it uses a configurable recent-message window and a maximum history-token limit.

This helps maintain conversational continuity while reducing unnecessary token consumption.

## Token Optimization

The application supports two modes:

### Baseline Mode

- Larger retrieval context.
- Larger conversation-history window.
- Less aggressive context filtering.
- Higher input-token allowance.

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

## Rate Limiting

Bucket4j is used to restrict excessive requests.

The default configuration allows up to 10 requests per minute per user.

When the request limit is exceeded, the application returns HTTP 429 (Too Many Requests).

Rate limiting and daily token/cost budgets operate as separate controls.

## API

| Endpoint | Method | Description |
|---|---|---|
| `/api/usage` | GET | Retrieves usage statistics |

Chat and conversation endpoints are available in the backend implementation.

### Example Usage Response

```json
{
  "requests": 42,
  "inputTokens": 18450,
  "outputTokens": 5210,
  "totalTokens": 23660,
  "estimatedCost": 0.084
}
```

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

Navigate to the backend directory:

```bash
cd backend
```

Run the Spring Boot application:

```bash
mvn spring-boot:run
```

Backend runs at:

`http://localhost:8080`

### Frontend Setup

Open another terminal:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the frontend:

```bash
npm run dev
```

Frontend runs at:

`http://localhost:5173`

Configure the required environment variables before starting the application.

## Testing

JUnit 5 is used for backend automated testing.

Testing areas include:

- RAG retrieval
- Known-answer responses
- Unsupported-question handling
- Token limits
- Cost calculation and budget enforcement
- Rate limiting
- Conversation memory
- Controller and service logic

Run backend tests using:

```bash
mvn test
```

## Optimization Experiment

The application provides Baseline and Optimized modes to compare token consumption and estimated LLM costs.

### Illustrative Comparison Results

| Metric | Baseline | Optimized | Reduction |
|---|---:|---:|---:|
| Average input tokens | 2,400 | 1,100 | 54.2% |
| Average output tokens | 180 | 150 | 16.7% |
| Average total tokens | 2,580 | 1,250 | 51.6% |
| Estimated cost/request | ₹0.040 | ₹0.020 | 50% |

**Note:** These are illustrative demo values, not actual measured results from the application. Replace them with the results obtained by running the Baseline vs Optimized comparison.

### Observations

- Optimized mode reduces input tokens by limiting retrieved context and conversation history.
- Chunk deduplication helps avoid sending repeated information to the LLM.
- Output token limits help control response length.
- Reduced token consumption can lower estimated LLM costs.
- Aggressive context reduction may affect answer quality if relevant information is removed.

The experiment evaluates the trade-off between token efficiency, estimated cost, and answer quality.

## Knowledge Base

The chatbot uses the following fictional company policy documents:

- Employee Benefits Policy
- Employee Expense Policy
- IT Support Policy
- Employee Leave Policy
- Security Awareness Policy
- Business Travel Policy
- Work From Home Policy

These documents serve as the knowledge source for answering user questions.

## Future Improvements

- Redis-based distributed rate limiting.
- Advanced conversation summarization.
- Improved retrieval evaluation.
- Authentication and user-specific access controls.
- More comprehensive integration testing.

---

**Project:** AI Knowledge Chatbot with RAG, Conversation Memory, Rate Limiting & Token/Cost Controls
