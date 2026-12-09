# Glow Studio RAG Testing

## Embedding Configuration

- Model: gemini-embedding-001
- Dimensions: 768
- Similarity: Cosine
- Document task: RETRIEVAL_DOCUMENT
- Query task: RETRIEVAL_QUERY

## Embedding API Tests

| Test | Expected | Actual | Status |
|---|---|---|---|
| Direct Gemini API | 768 dimensions | Pending | Pending |
| Spring Boot embedding API | 768 dimensions | Pending | Pending |
| Relevant English question | Relevant similarity | Pending | Pending |
| Paraphrased question | Relevant similarity | Pending | Pending |
| Unrelated question | Lower similarity | Pending | Pending |
| Hinglish question | Relevant similarity | Pending | Pending |
| Empty input | HTTP 400 | Pending | Pending |
| Existing AI chat | Works normally | Pending | Pending |

## Observations

Record actual similarity scores and any failures here.