# REST API Examples

Base URL: `http://localhost:8080`

## 1. Health Check

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/health" -Method Get
```

## 2. Trigger Knowledge Base Ingestion

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/ingest" -Method Post
```

## 3. Create a Conversation

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/conversations" -Method Post
```

## 4. Ask a Policy Question (`POST /api/chat`)

```powershell
$body = @{
  message = "How many annual leave days do employees receive?"
  mode = "OPTIMIZED"
} | ConvertTo-Json

Invoke-RestMethod -Uri "http://localhost:8080/api/chat" -Method Post -ContentType "application/json" -Body $body
```

Example response shape (values vary with actual model response):

```json
{
  "conversationId": "a1b2c3d4-...",
  "answer": "Eligible employees receive 24 working days of annual leave per calendar year.",
  "sources": ["Employee_Leave_Policy.txt"],
  "mode": "OPTIMIZED",
  "usage": {
    "inputTokens": 480,
    "contextTokens": 120,
    "historyTokens": 0,
    "outputTokens": 28,
    "totalTokens": 508,
    "estimatedCost": 0.00000000,
    "currency": "INR",
    "estimated": false
  }
}
```

## 5. List Conversations & Get History

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/conversations" -Method Get
Invoke-RestMethod -Uri "http://localhost:8080/api/conversations/<conversationId>" -Method Get
```

## 6. Delete / Clear Conversation

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/conversations/<conversationId>" -Method Delete
```

## 7. Get Usage Metrics

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/usage" -Method Get
```

## 8. Run Baseline vs Optimized Comparison

```powershell
Invoke-RestMethod -Uri "http://localhost:8080/api/experiments/compare" -Method Post
```
