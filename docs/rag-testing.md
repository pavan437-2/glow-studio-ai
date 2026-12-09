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
## Document Processing Tests

| Test | Expected | Actual | Status |
|---|---|---|---|
| TXT extraction | Text extracted | Pending | Pending |
| PDF extraction | Text and page numbers | Pending | Pending |
| DOCX extraction | Paragraphs extracted | Pending | Pending |
| DOCX table extraction | Table data extracted | Pending | Pending |
| Large document | Multiple chunks | Pending | Pending |
| Duplicate file hash | Identical hash | Pending | Pending |
| Empty document | HTTP 400 | Pending | Pending |
| Unsupported file | HTTP 415 | Pending | Pending |
| Invalid PDF signature | HTTP 400 | Pending | Pending |
| Oversized document | HTTP 413 | Pending | Pending |
| Scanned PDF | HTTP 422 | Pending | Pending |
| MongoDB indexes | Created successfully | Pending | Pending |

## Processing Configuration

- Supported formats: PDF, DOCX, TXT
- Maximum file size: 5 MB
- Maximum PDF pages: 100
- Maximum extracted characters: 60000
- Maximum chunks: 100
- Chunk size: 1200 characters
- Target overlap: 200 characters
- Duplicate detection: SHA-256
- PDF page metadata preserved
- Original binary files are not retained

## Document Ingestion Tests

| Test | Expected | Actual | Status |
|---|---|---|---|
| Upload policy document | HTTP 201, READY | Pending | Pending |
| Upload FAQ document | HTTP 201, READY | Pending | Pending |
| Upload price list | HTTP 201, READY | Pending | Pending |
| List documents | All uploaded documents | Pending | Pending |
| Get document details | Correct metadata | Pending | Pending |
| Get knowledge chunks | Extracted text | Pending | Pending |
| Embedding dimensions | 768 | Pending | Pending |
| Duplicate file | HTTP 409 | Pending | Pending |
| Renamed duplicate | HTTP 409 | Pending | Pending |
| Empty title | HTTP 400 | Pending | Pending |
| Invalid document type | HTTP 400 | Pending | Pending |
| Embedding API failure | FAILED status | Pending | Pending |
| Failed document chunks | Zero chunks | Pending | Pending |
| Delete document | HTTP 204 | Pending | Pending |
| Cascading deletion | No orphan chunks | Pending | Pending |
| Retrieve deleted document | HTTP 404 | Pending | Pending |

## Ingestion Architecture

- Document extraction and validation
- SHA-256 duplicate detection
- Character-based text chunking
- Gemini embedding generation
- Embedding generation outside MongoDB transactions
- Atomic chunk storage and document activation
- Transactional document deletion
- Failed documents excluded from retrieval
- Development-only knowledge management endpoints