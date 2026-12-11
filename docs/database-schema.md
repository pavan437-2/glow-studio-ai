# Glow Studio AI — Database Schema Documentation

## 1. Database Overview

Glow Studio AI uses MongoDB Atlas as its primary database.

MongoDB stores salon configuration, customer appointments, stylist schedules, AI conversation state, knowledge documents, administrator accounts and operational records.

MongoDB Atlas Vector Search is used for semantic retrieval of salon-specific knowledge.

### Database Technology

| Component | Technology |
|---|---|
| Database | MongoDB Atlas |
| Data Access | Spring Data MongoDB |
| Data Format | BSON Documents |
| Vector Search | MongoDB Atlas Vector Search |
| Transaction Management | Spring Data MongoDB Transactions |
| Embedding Model | gemini-embedding-001 |
| Vector Dimensions | 768 |
| Similarity Metric | Cosine |

## 2. Collection Overview

The following table describes the logical database collections.

| Collection | Purpose |
|---|---|
| services | Salon services, prices and durations |
| stylists | Stylist profiles and service eligibility |
| stylist schedules | Working hours, breaks and weekly offs |
| holidays | Salon and stylist holidays |
| appointments | Customer appointment records |
| slot reservations | Reserved appointment time units |
| chat sessions | AI conversation state and pending actions |
| knowledge_documents | Uploaded document metadata |
| knowledge_chunks | Extracted text chunks and embeddings |
| handover_requests | Customer requests for human assistance |
| admin_users | Administrator accounts |
| reminder_logs | Appointment reminder drafts and history |

Collection names for operational entities should be checked against their corresponding Java @Document annotations.

## 3. Database Relationships

MongoDB uses document identifiers and application-managed references rather than traditional relational foreign keys.

```mermaid
erDiagram
    SERVICE ||--o{ APPOINTMENT : selected_for
    STYLIST ||--o{ APPOINTMENT : performs
    STYLIST }o--o{ SERVICE : eligible_for
    STYLIST ||--o{ STYLIST_SCHEDULE : follows
    STYLIST o|--o{ HOLIDAY : associated_with
    APPOINTMENT ||--o{ SLOT_RESERVATION : reserves
    APPOINTMENT ||--o{ REMINDER_LOG : generates
    CHAT_SESSION ||--o{ HANDOVER_REQUEST : creates
    KNOWLEDGE_DOCUMENT ||--o{ KNOWLEDGE_CHUNK : contains
```

Salon-wide holidays do not require an individual stylist reference.

Pending AI actions and verified appointment context are managed as part of the conversation state.

## 4. Services

The service collection stores the services offered by the salon.

### Logical Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique service identifier |
| name | String | Service name |
| description | String | Service description |
| durationMinutes | Integer | Appointment duration |
| price | Decimal | Service price |
| active | Boolean | Service availability |

### Illustrative Document

```json
{
  "_id": "service_001",
  "name": "Haircut",
  "description": "Professional haircut and styling",
  "durationMinutes": 45,
  "price": 550,
  "active": true
}
```

Service information is managed through the administrator dashboard.

Customers can select active services only.

Prices and durations are retrieved dynamically from the database.

## 5. Stylists

The stylist collection stores salon staff information and their eligible services.

### Logical Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique stylist identifier |
| name | String | Stylist name |
| service eligibility | List of identifiers | Services the stylist can perform |
| active | Boolean | Stylist availability |

### Illustrative Document

```json
{
  "_id": "stylist_001",
  "name": "Priya",
  "serviceIds": [
    "service_001",
    "service_002"
  ],
  "active": true
}
```

A stylist can perform multiple services.

A service can be performed by multiple stylists.

The backend validates stylist eligibility before returning availability or creating an appointment.

## 6. Stylist Schedules

Stylist schedules define regular working arrangements.

### Logical Information

| Field | Type | Description |
|---|---|---|
| id | String | Unique schedule identifier |
| stylistId | String | Associated stylist |
| dayOfWeek | Enum | Day of the week |
| working status | Boolean | Whether the stylist works on that day |
| startTime | LocalTime | Working start time |
| endTime | LocalTime | Working end time |
| breaks | Array | Scheduled break intervals |

### Illustrative Schedule

```json
{
  "_id": "schedule_001",
  "stylistId": "stylist_001",
  "dayOfWeek": "MONDAY",
  "working": true,
  "startTime": "10:00",
  "endTime": "19:00",
  "breaks": [
    {
      "startTime": "13:00",
      "endTime": "14:00"
    }
  ]
}
```

The availability engine uses working hours, weekly offs and breaks to calculate appointment availability.

The example represents the logical schedule structure rather than an exact serialized Java model.

## 7. Holidays

Holiday records represent exceptional closures.

The system supports salon-wide holidays and individual stylist holidays.

### Logical Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique holiday identifier |
| date | LocalDate | Holiday date |
| stylistId | String or null | Associated stylist when applicable |
| reason | String | Reason for closure |
| scope | Logical category | Salon-wide or stylist-specific |

### Illustrative Document

```json
{
  "_id": "holiday_001",
  "date": "2026-12-25",
  "stylistId": null,
  "reason": "Christmas holiday"
}
```

Salon-wide holidays prevent appointment booking for the entire salon.

Stylist-specific holidays prevent bookings for the affected stylist.

## 8. Appointments

Appointments store customer booking information and appointment status.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique appointment identifier |
| customerName | String | Customer name |
| customerPhone | String | Customer contact number |
| customerEmail | String | Customer email address |
| serviceId | String | Selected service identifier |
| serviceName | String | Service name at booking time |
| stylistId | String | Selected stylist identifier |
| stylistName | String | Stylist name at booking time |
| durationMinutes | Integer | Appointment duration |
| price | Decimal128 | Appointment price |
| startTime | Instant | Appointment start timestamp |
| endTime | Instant | Appointment end timestamp |
| status | AppointmentStatus | Current appointment status |
| source | BookingSource | Booking origin |
| notes | String | Additional appointment information |
| managementTokenHash | String | Hashed management credential |
| createdAt | Instant | Record creation timestamp |
| updatedAt | Instant | Last modification timestamp |

### Appointment Statuses

- CONFIRMED
- CANCELLED
- COMPLETED
- NO_SHOW

### Appointment Lifecycle

```mermaid
stateDiagram-v2
    [*] --> CONFIRMED
    CONFIRMED --> CANCELLED
    CONFIRMED --> COMPLETED
    CONFIRMED --> NO_SHOW
    CANCELLED --> [*]
    COMPLETED --> [*]
    NO_SHOW --> [*]
```

Rescheduling updates an existing confirmed appointment after validating the requested replacement slot.

### Illustrative Document

```json
{
  "_id": "appointment_001",
  "customerName": "Demo Customer",
  "customerPhone": "9000000000",
  "customerEmail": "customer@example.com",
  "serviceId": "service_001",
  "serviceName": "Haircut",
  "stylistId": "stylist_001",
  "stylistName": "Priya",
  "durationMinutes": 45,
  "price": {
    "$numberDecimal": "550.00"
  },
  "startTime": {
    "$date": "2026-12-15T04:30:00Z"
  },
  "endTime": {
    "$date": "2026-12-15T05:15:00Z"
  },
  "status": "CONFIRMED",
  "notes": "",
  "managementTokenHash": "<hashed-management-token>"
}
```

The example contains fictional customer information and omits some audit fields.

### Appointment Snapshots

Service name, stylist name, duration and price are stored in the appointment record.

This preserves relevant booking information even when salon configuration changes later.

### Appointment Management Credentials

The original management token is provided to the authorized customer.

The database stores its hash rather than the original plaintext token.

The hash is excluded from public appointment responses.

## 9. Slot Reservations

Slot reservations prevent multiple appointments from occupying the same stylist time unit.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique reservation identifier |
| appointmentId | String | Associated appointment |
| stylistId | String | Reserved stylist |
| slotStart | Instant | Start of the reserved time unit |

### Reservation Interval

The booking engine uses 15-minute reservation units.

For a 45-minute appointment starting at 10:00 AM:

| Reservation | Start Time |
|---|---|
| Slot 1 | 10:00 AM |
| Slot 2 | 10:15 AM |
| Slot 3 | 10:30 AM |

The appointment ends at 10:45 AM.

### Illustrative Documents

```json
[
  {
    "_id": "reservation_001",
    "appointmentId": "appointment_001",
    "stylistId": "stylist_001",
    "slotStart": {
      "$date": "2026-12-15T04:30:00Z"
    }
  },
  {
    "_id": "reservation_002",
    "appointmentId": "appointment_001",
    "stylistId": "stylist_001",
    "slotStart": {
      "$date": "2026-12-15T04:45:00Z"
    }
  },
  {
    "_id": "reservation_003",
    "appointmentId": "appointment_001",
    "stylistId": "stylist_001",
    "slotStart": {
      "$date": "2026-12-15T05:00:00Z"
    }
  }
]
```

### Unique Compound Index

The reservation collection maintains a unique compound index on:

```javascript
{
  stylistId: 1,
  slotStart: 1
}
```

Index option:

```javascript
{
  unique: true
}
```

This prevents duplicate reservations for the same stylist and time unit.

Different stylists can have appointments at the same time.

### Transactional Booking

```mermaid
flowchart TD
    A[Booking Request] --> B[Validate Availability]
    B --> C[Start Transaction]
    C --> D[Insert Appointment]
    D --> E[Insert Slot Reservations]
    E --> F{All Reservations Successful?}
    F -->|Yes| G[Commit Transaction]
    F -->|No| H[Rollback Transaction]
    G --> I[Return Booking Confirmation]
    H --> J[Return Booking Conflict]
```

If any reservation conflicts with an existing reservation, the transaction is rolled back.

This prevents partially created appointments.

Cancellation releases the associated reservations.

Rescheduling updates the appointment and reservation records transactionally.

## 10. Chat Sessions

Chat sessions persist conversational state between customer messages.

### Logical Information

| Field | Description |
|---|---|
| session identifier | Secure conversation identifier |
| messages | Conversation history |
| pending action | Prepared appointment action |
| verified appointment | Authorized appointment context |
| expiration timestamp | Session validity |
| version | Optimistic locking information |

### Embedded Chat Message

| Field | Type | Description |
|---|---|---|
| role | String | User or model |
| content | String | Message text |
| timestamp | Instant | Message timestamp |
| citations | Array | Knowledge source references |

### Illustrative Message

```json
{
  "role": "user",
  "content": "What services do you offer?",
  "timestamp": {
    "$date": "2026-12-11T09:00:00Z"
  },
  "citations": []
}
```

### Conversation Configuration

| Parameter | Value |
|---|---|
| Session duration | 24 hours |
| Maximum retained messages | 30 |
| Session identifier generation | SecureRandom |
| Concurrency protection | Optimistic locking |

Session expiration is checked by the backend.

Expiration does not necessarily imply immediate physical deletion of the database document.

## 11. Pending AI Actions

Pending actions represent appointment modifications that require explicit customer confirmation.

Supported action types:

- CREATE_BOOKING
- CANCEL_BOOKING
- RESCHEDULE_BOOKING

### Logical Information

| Information | Description |
|---|---|
| Action identifier | Identifies the prepared operation |
| Action type | Requested appointment modification |
| Action payload | Validated operation parameters |
| Action status | Current execution state |
| Expiration | Validity of the prepared action |
| Execution result | Recorded outcome when available |

### Action Workflow

```mermaid
flowchart TD
    A[AI Prepares Action] --> B[Pending Confirmation]
    B --> C{Customer Decision}
    C -->|Reject| D[Discard Action]
    C -->|Confirm| E[Validate and Execute]
    E --> F{Execution Outcome}
    F -->|Success| G[Record Successful Result]
    F -->|Failure| H[Record Failure]
    F -->|Uncertain| I[Resolve Actual Outcome]
```

Preparing an action does not itself modify an appointment.

The backend executes the action only after explicit confirmation.

Recovery mechanisms help avoid blindly repeating operations when transaction outcomes are uncertain.

## 12. Knowledge Documents

Collection name:

knowledge_documents

This collection stores metadata for uploaded salon knowledge documents.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique document identifier |
| version | Long | Optimistic locking version |
| title | String | Document title |
| fileName | String | Original file name |
| contentType | String | File content type |
| documentType | Enum | Knowledge category |
| status | Enum | Processing status |
| contentHash | String | SHA-256 content hash |
| fileSize | Long | Original file size in bytes |
| chunkCount | Integer | Number of generated chunks |
| embeddingModel | String | Embedding model identifier |
| embeddingDimensions | Integer | Vector dimensions |
| errorMessage | String | Processing error information |
| createdAt | Instant | Creation timestamp |
| updatedAt | Instant | Modification timestamp |

### Document Types

- PRICE_LIST
- POLICY
- FAQ
- OTHER

### Document Statuses

- PROCESSING
- READY
- FAILED
- DELETING

### Illustrative Document

```json
{
  "_id": "knowledge_document_001",
  "title": "Salon Cancellation Policy",
  "fileName": "salon-policy.txt",
  "contentType": "text/plain",
  "documentType": "POLICY",
  "status": "READY",
  "contentHash": "<sha256-content-hash>",
  "fileSize": 1200,
  "chunkCount": 2,
  "embeddingModel": "gemini-embedding-001",
  "embeddingDimensions": 768
}
```

The original uploaded binary file is not retained by the current ingestion implementation.

Extracted knowledge content is stored in the knowledge chunks collection.

### Indexes

- Unique index on contentHash
- Index on status

The unique content hash prevents duplicate ingestion of identical file content.

## 13. Knowledge Chunks

Collection name:

knowledge_chunks

This collection stores extracted document text and semantic embeddings.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique chunk identifier |
| documentId | String | Parent knowledge document |
| chunkIndex | Integer | Chunk position |
| content | String | Extracted text |
| sourceTitle | String | Source document title |
| sourceFileName | String | Source file name |
| documentType | Enum | Knowledge category |
| pageNumber | Integer or null | Source page number |
| embeddingModel | String | Embedding model |
| embeddingDimensions | Integer | Vector dimensions |
| embedding | Array of Double | Semantic embedding |
| active | Boolean | Retrieval eligibility |
| createdAt | Instant | Creation timestamp |

### Illustrative Document

```json
{
  "_id": "knowledge_chunk_001",
  "documentId": "knowledge_document_001",
  "chunkIndex": 0,
  "content": "Customers should contact salon staff for cancellation-related assistance.",
  "sourceTitle": "Salon Cancellation Policy",
  "sourceFileName": "salon-policy.txt",
  "documentType": "POLICY",
  "pageNumber": null,
  "embeddingModel": "gemini-embedding-001",
  "embeddingDimensions": 768,
  "active": true
}
```

The embedding array is omitted from this example for readability.

Each stored embedding contains 768 numeric values.

### Compound Index

A unique compound index is maintained on:

```javascript
{
  documentId: 1,
  chunkIndex: 1
}
```

This prevents duplicate chunk positions within the same document.

### Document-to-Chunk Relationship

```mermaid
flowchart TD
    D[Knowledge Document]
    D --> C1[Chunk 0]
    D --> C2[Chunk 1]
    D --> C3[Chunk 2]
    C1 --> E1[768-Dimensional Vector]
    C2 --> E2[768-Dimensional Vector]
    C3 --> E3[768-Dimensional Vector]
```

A single knowledge document can contain multiple chunks.

Deleting a knowledge document also removes its associated chunks through application-managed deletion logic.

## 14. MongoDB Atlas Vector Search

The vector search index is configured on the knowledge_chunks collection.

### Index Configuration

| Parameter | Value |
|---|---|
| Index name | knowledge_vector_index |
| Vector field | embedding |
| Dimensions | 768 |
| Similarity | cosine |
| Top K | 5 |
| Candidate count | 100 |
| Minimum score | 0.65 |

### Vector Search Index Definition

```json
{
  "fields": [
    {
      "type": "vector",
      "path": "embedding",
      "numDimensions": 768,
      "similarity": "cosine"
    },
    {
      "type": "filter",
      "path": "active"
    },
    {
      "type": "filter",
      "path": "documentType"
    },
    {
      "type": "filter",
      "path": "embeddingModel"
    },
    {
      "type": "filter",
      "path": "embeddingDimensions"
    }
  ]
}
```

### Retrieval Process

```mermaid
flowchart TD
    A[Customer Question] --> B[Generate Query Embedding]
    B --> C[Atlas Vector Search]
    C --> D[Apply Metadata Filters]
    D --> E[Filter Similarity Scores]
    E --> F[Validate Parent Document Status]
    F --> G[Return Relevant Chunks]
    G --> H[Gemini Generates Grounded Answer]
```

The backend checks that retrieved chunks belong to ready knowledge documents.

Embedding model and dimension filters prevent incompatible vectors from being retrieved.

Current operational information is retrieved from the relevant operational collections rather than from potentially outdated knowledge documents.

## 15. Human Handover Requests

Collection name:

handover_requests

This collection stores customer requests requiring human assistance.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique request identifier |
| version | Long | Optimistic locking version |
| sessionId | String | Associated chat session |
| customerName | String | Customer name |
| customerPhone | String | Customer contact number |
| customerEmail | String | Customer email |
| reason | Enum | Handover reason |
| summary | String | Request summary |
| status | Enum | Current request status |
| assignedTo | String | Assigned staff member |
| staffNotes | String | Internal staff notes |
| createdAt | Instant | Creation timestamp |
| updatedAt | Instant | Modification timestamp |
| resolvedAt | Instant | Resolution timestamp |

### Handover Reasons

- CUSTOMER_REQUEST
- INSUFFICIENT_KNOWLEDGE
- SPECIAL_SERVICE_REQUEST
- PAYMENT_ISSUE
- COMPLAINT
- APPOINTMENT_ISSUE
- OTHER

### Handover Statuses

- OPEN
- IN_PROGRESS
- RESOLVED

### Illustrative Document

```json
{
  "_id": "handover_001",
  "sessionId": "<chat-session-identifier>",
  "customerName": "Demo Customer",
  "customerPhone": "9000000000",
  "customerEmail": "customer@example.com",
  "reason": "SPECIAL_SERVICE_REQUEST",
  "summary": "Customer requires assistance with a customized salon service.",
  "status": "OPEN",
  "assignedTo": null,
  "staffNotes": "",
  "resolvedAt": null
}
```

A handover request is created after customer consent.

A partial unique index prevents multiple active handover requests for the same conversation session.

Resolved requests remain available for administrative review.

## 16. Administrator Accounts

Collection name:

admin_users

This collection stores administrator authentication information.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique administrator identifier |
| name | String | Administrator name |
| email | String | Login email |
| passwordHash | String | BCrypt password hash |
| role | Enum | Administrator role |
| active | Boolean | Account status |
| createdAt | Instant | Creation timestamp |
| updatedAt | Instant | Modification timestamp |
| lastLoginAt | Instant | Most recent login timestamp |

### Illustrative Document

```json
{
  "_id": "admin_001",
  "name": "Anjali",
  "email": "admin@example.com",
  "passwordHash": "<bcrypt-password-hash>",
  "role": "ADMIN",
  "active": true
}
```

### Security

- Passwords are hashed using BCrypt.
- Plaintext passwords are not stored in MongoDB.
- Password hashes are excluded from public API responses.
- Administrator email addresses are normalized.
- A unique email index prevents duplicate administrator accounts.
- Disabled accounts cannot authenticate through the normal login flow.

Administrator authentication uses server-side HTTP sessions.

The administrator account collection is separate from the HTTP session mechanism.

## 17. Reminder Logs

Collection name:

reminder_logs

This collection stores appointment reminder drafts and manual delivery history.

### Fields

| Field | Type | Description |
|---|---|---|
| id | String | Unique reminder identifier |
| version | Long | Optimistic locking version |
| appointmentId | String | Associated appointment |
| customerName | String | Customer name snapshot |
| serviceName | String | Service name snapshot |
| stylistName | String | Stylist name snapshot |
| appointmentStartTime | Instant | Appointment time snapshot |
| message | String | Reminder message |
| language | Enum | Reminder language |
| channel | Enum | Communication channel |
| status | Enum | Reminder status |
| aiGenerated | Boolean | Whether Gemini generated the draft |
| manuallyEdited | Boolean | Whether staff edited the message |
| createdBy | String | Administrator who created the draft |
| sentBy | String | Administrator who confirmed delivery |
| createdAt | Instant | Creation timestamp |
| updatedAt | Instant | Modification timestamp |
| sentAt | Instant | Manual delivery confirmation timestamp |

### Supported Languages

- ENGLISH
- HINDI
- HINGLISH

### Supported Channels

- WHATSAPP
- SMS
- EMAIL
- OTHER

### Reminder Statuses

- DRAFT
- SENT
- DISCARDED

### Illustrative Document

```json
{
  "_id": "reminder_001",
  "appointmentId": "appointment_001",
  "customerName": "Demo Customer",
  "serviceName": "Haircut",
  "stylistName": "Priya",
  "appointmentStartTime": {
    "$date": "2026-12-15T04:30:00Z"
  },
  "message": "Hello! This is a reminder about your haircut appointment at Glow Studio tomorrow at 10:00 AM.",
  "language": "ENGLISH",
  "channel": "WHATSAPP",
  "status": "DRAFT",
  "aiGenerated": true,
  "manuallyEdited": false,
  "createdBy": "admin@example.com",
  "sentBy": null,
  "sentAt": null
}
```

Reminder records retain appointment snapshots to detect outdated drafts after appointment modifications.

Customer phone numbers and email addresses are retrieved from the appointment rather than duplicated in reminder logs.

The SENT status represents administrator-confirmed manual delivery.

It does not represent an automatically verified external delivery receipt.

## 18. Database Index Strategy

The application uses database indexes to enforce important uniqueness constraints and support knowledge retrieval.

### Implemented Indexes

| Collection | Index Fields | Purpose |
|---|---|---|
| Slot reservations | stylistId, slotStart | Prevent duplicate reservations |
| knowledge_documents | contentHash | Prevent duplicate document ingestion |
| knowledge_documents | status | Support document status queries |
| knowledge_chunks | documentId, chunkIndex | Prevent duplicate chunk positions |
| knowledge_chunks | embedding and metadata filters | Semantic vector retrieval |
| admin_users | email | Prevent duplicate administrator accounts |
| handover_requests | sessionId with active-status filter | Prevent duplicate active handovers |

### Additional Index Candidates

The following fields may benefit from additional indexes as data volume grows:

| Collection | Candidate Fields |
|---|---|
| Appointments | startTime |
| Appointments | stylistId, startTime |
| Appointments | customerPhone |
| Appointments | status, startTime |
| Slot reservations | appointmentId |
| Reminder logs | appointmentId, status |
| Reminder logs | createdAt |
| Chat sessions | expiration timestamp |

These are optimization candidates and should not be interpreted as confirmed existing indexes.

Index creation should be based on actual query patterns and MongoDB execution plans.

## 19. Database Transaction Management

Transactions are used for appointment operations that modify multiple documents.

### Appointment Creation

- Validate the selected service and stylist.
- Validate appointment availability.
- Create the appointment.
- Create the required slot reservations.
- Commit the transaction.

### Appointment Cancellation

- Validate appointment authorization.
- Validate appointment status.
- Update the appointment status.
- Release associated slot reservations.
- Commit the transaction.

### Appointment Rescheduling

- Validate appointment authorization.
- Validate the requested replacement slot.
- Update slot reservations.
- Update appointment timing.
- Commit the transaction.

If a transaction fails, related database changes are rolled back.

Transient transaction errors and uncertain commit outcomes require different recovery strategies.

The application avoids blindly retrying operations when the commit result is unknown.

## 20. Date and Time Management

The salon uses the Asia/Kolkata time zone.

### Storage Strategy

| Information | Representation |
|---|---|
| Appointment start time | Instant |
| Appointment end time | Instant |
| Record creation time | Instant |
| Record modification time | Instant |
| Working hours | Local time |
| Holiday date | Local date |

MongoDB stores appointment timestamps using UTC-based BSON dates.

The application converts timestamps to Indian Standard Time for customer and administrator displays.

### Example

| Representation | Value |
|---|---|
| Salon appointment time | 10:00 AM IST |
| UTC timestamp | 04:30 AM UTC |
| Time zone | Asia/Kolkata |

The weekly calendar groups appointments according to the salon's local calendar dates.

## 21. Data Integrity

The application maintains data integrity through:

- Backend request validation
- Unique database indexes
- MongoDB transactions
- Appointment status validation
- Stylist eligibility validation
- Optimistic locking on selected entities
- Explicit AI action confirmation
- Knowledge document status validation
- Appointment management token verification

MongoDB references are managed by the application.

The database does not enforce traditional relational foreign key constraints.

## 22. Data Privacy and Security

The database contains customer contact information and administrator authentication records.

The application uses the following protections:

- BCrypt administrator password hashing
- Hashed appointment management tokens
- Protected administrator APIs
- Session-based authentication
- CSRF protection
- Environment-based database credentials
- Restricted public response objects
- Controlled AI tool execution

Sensitive credentials should never be committed to source control.

Database examples in this documentation use fictional values.

Production deployment would require additional access-control review, retention policies, monitoring and network security hardening.

## 23. Data Lifecycle

| Entity | Lifecycle |
|---|---|
| Services | Created, updated, activated or deactivated |
| Stylists | Created, updated, activated or deactivated |
| Schedules | Configured and updated |
| Holidays | Created, updated or removed |
| Appointments | Confirmed, rescheduled, completed, cancelled or marked no-show |
| Slot reservations | Created, replaced or released |
| Chat sessions | Created, updated and expired |
| Knowledge documents | Uploaded, processed, made ready or deleted |
| Knowledge chunks | Generated, indexed and removed |
| Handover requests | Opened, processed and resolved |
| Administrator accounts | Created, updated or disabled |
| Reminder logs | Drafted, edited, marked sent or discarded |

## 24. Database Design Decisions

| Decision | Reason |
|---|---|
| MongoDB Atlas | Flexible document storage and vector search |
| Application-managed references | Support relationships between independent documents |
| Appointment snapshots | Preserve relevant historical booking information |
| Separate slot reservations | Prevent concurrent booking conflicts |
| Unique compound indexes | Enforce reservation uniqueness |
| Transactions | Maintain atomic appointment operations |
| Separate knowledge documents and chunks | Support scalable knowledge ingestion and retrieval |
| Content hashing | Detect duplicate uploaded documents |
| Vector embeddings | Enable semantic knowledge retrieval |
| Hashed management tokens | Protect appointment management credentials |
| Optimistic locking | Detect conflicting updates on selected records |
| Reminder snapshots | Detect outdated reminder drafts |

## 25. Future Database Improvements

- Additional indexes based on query execution plans
- Automated expired-session cleanup
- Database backup and recovery procedures
- Customer data retention policies
- Dedicated audit event collection
- Multi-branch salon support
- Advanced reporting and analytics
- Improved production database access restrictions

## 26. Conclusion

The Glow Studio AI database architecture supports traditional appointment management, conversational AI, semantic knowledge retrieval and administrator operations.

MongoDB transactions and unique reservation indexes protect appointment integrity.

MongoDB Atlas Vector Search enables salon-specific knowledge retrieval without requiring a separate vector database.

The design keeps authoritative operational data under backend control while allowing AI to interpret customer requests and generate conversational responses.
