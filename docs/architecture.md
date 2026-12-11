# Glow Studio AI — System Architecture

## 1. Architecture Overview

Glow Studio AI follows a layered full-stack architecture that separates presentation, business logic, AI orchestration, security and data persistence.

The system consists of five major components:

- React frontend
- Spring Boot backend
- MongoDB Atlas database
- Gemini AI integration
- MongoDB Atlas Vector Search

### High-Level Architecture

```mermaid
flowchart TD
    C[Customer] --> F[React Frontend]
    A[Administrator] --> F

    F --> V[Vercel API Proxy]
    V --> B[Spring Boot Backend]

    B --> S[Spring Security]
    S --> RC[REST Controllers]

    RC --> BL[Business Logic]
    RC --> AI[AI Orchestration]

    BL --> RP[Repositories]
    RP --> DB[(MongoDB Atlas)]

    AI --> G[Gemini 3.5 Flash Lite]
    AI --> T[Function Calling Tools]

    T --> BL
    T --> R[RAG Retrieval]

    R --> E[Gemini Embedding Model]
    R --> VS[Atlas Vector Search]

    VS --> DB
```

## 2. Frontend Architecture

The frontend is implemented using React, TypeScript and Vite.

### Frontend Layers

| Layer | Responsibility |
|---|---|
| Pages | Customer and administrator screens |
| Components | Reusable UI components |
| Services | Backend API communication |
| Types | TypeScript interfaces |
| Context | Administrator authentication state |
| Hooks | Reusable React logic |
| Utils | Date, time and formatting utilities |

### Customer Interface

The customer interface provides:

- Home page
- Appointment booking
- Appointment management
- AI conversational assistant
- Human support requests

### Administrator Interface

The administrator interface provides:

- Administrator login
- Management dashboard
- Service management
- Stylist management
- Schedule management
- Holiday management
- Daily appointment view
- Weekly appointment calendar
- Knowledge document management
- Human handover management
- AI morning briefing
- Appointment reminder management

### Frontend Routing

| Route | Purpose |
|---|---|
| / | Home page |
| /book | Appointment booking |
| /manage-booking | Manage existing appointments |
| /chat | AI assistant |
| /admin/login | Administrator login |
| /admin | Administrator dashboard |
| /admin/services | Service management |
| /admin/stylists | Stylist management |
| /admin/schedules | Schedule management |
| /admin/holidays | Holiday management |
| /admin/day-view | Daily and weekly appointment views |
| /admin/knowledge | Knowledge management |
| /admin/handovers | Human handover management |
| /admin/reminders | Appointment reminder management |

Administrator routes are protected using React authentication context and protected route components.

Backend authorization remains responsible for enforcing access control.

## 3. Backend Architecture

The backend is implemented using Java 25 and Spring Boot 4.2.0.

The backend follows a layered architecture.

```mermaid
flowchart TD
    A[HTTP Request] --> B[Spring Security Filters]
    B --> C[REST Controller]
    C --> D[Service Layer]
    D --> E[Repository Layer]
    E --> F[(MongoDB Atlas)]
```

### Backend Package Responsibilities

| Package | Responsibility |
|---|---|
| controller | REST API endpoints |
| service | Business logic and validation |
| repository | MongoDB data access |
| model | Database entities |
| dto | Request and response objects |
| security | Authentication and authorization |
| ai/client | Gemini API communication |
| ai/config | AI configuration |
| ai/service | AI conversation orchestration |
| ai/tool | Function calling tools |
| ai/prompt | AI system instructions |
| ai/rag | Knowledge ingestion and retrieval |

### Architectural Principles

- Separation of concerns
- Reusable business logic
- Server-side validation
- Database-driven operational information
- Explicit AI action confirmation
- Environment-based configuration
- Transactional appointment operations

## 4. Appointment Booking Architecture

The booking engine is responsible for validating and creating customer appointments.

Both traditional booking and AI-assisted booking use backend-controlled appointment logic.

### Booking Validation

Before creating an appointment, the backend validates:

- Service existence and active status
- Stylist existence and active status
- Stylist eligibility for the selected service
- Appointment date and time
- Service duration
- Stylist working hours
- Weekly offs
- Scheduled breaks
- Salon holidays
- Stylist holidays
- Existing slot reservations
- Maximum booking window

### Booking Workflow

```mermaid
flowchart TD
    A[Customer Selects Service] --> B[Retrieve Eligible Stylists]
    B --> C[Select Stylist and Date]
    C --> D[Calculate Available Slots]
    D --> E[Select Appointment Slot]
    E --> F[Enter Customer Details]
    F --> G[Validate Booking Request]

    G --> H{Slot Available?}

    H -->|No| I[Return Availability Conflict]
    H -->|Yes| J[Start MongoDB Transaction]

    J --> K[Create Appointment]
    K --> L[Create Slot Reservations]
    L --> M[Commit Transaction]
    M --> N[Return Booking Confirmation]
```

## 5. Double Booking Prevention

The system uses a reservation-based approach to prevent overlapping appointments.

Appointment durations are represented using 15-minute reservation units.

For example, a 45-minute haircut starting at 10:00 AM reserves:

- 10:00 AM
- 10:15 AM
- 10:30 AM

The appointment ends at 10:45 AM.

A unique compound index is maintained on:

- stylistId
- slotStart

This prevents two appointments from reserving the same time unit for the same stylist.

### Concurrent Booking Workflow

```mermaid
flowchart TD
    A[Customer A Requests Slot] --> C[Booking Transaction A]
    B[Customer B Requests Same Slot] --> D[Booking Transaction B]

    C --> E[(Slot Reservation Collection)]
    D --> E

    E --> F{Unique Index Validation}

    F --> G[One Transaction Succeeds]
    F --> H[Conflicting Transaction Rejected]
```

MongoDB transactions ensure that appointment creation and slot reservation operations are performed atomically.

Cancellation releases the associated reservations.

Rescheduling updates the appointment and its reservations through validated transactional operations.

## 6. Appointment Availability Architecture

Availability is calculated dynamically rather than using permanently generated appointment slots.

The availability engine considers:

- Selected service duration
- Stylist eligibility
- Stylist schedule
- Working hours
- Breaks
- Weekly offs
- Holidays
- Existing reservations
- Current date and time

```mermaid
flowchart TD
    A[Availability Request] --> B[Load Service and Stylist]
    B --> C[Load Working Schedule]
    C --> D[Check Holidays and Weekly Offs]
    D --> E[Generate Candidate Slots]
    E --> F[Remove Break Conflicts]
    F --> G[Remove Existing Reservation Conflicts]
    G --> H[Validate Service Duration]
    H --> I[Return Available Slots]
```

The salon operates using the Asia/Kolkata time zone.

Appointment timestamps are stored using UTC-based Instant values and displayed in the salon's local time zone.

## 7. AI Assistant Architecture

The conversational assistant uses Google Gemini native function calling.

### AI Configuration

| Parameter | Value |
|---|---|
| Generation model | gemini-3.5-flash-lite |
| Integration | Gemini REST API |
| Tool execution | Java backend |
| Conversation storage | MongoDB |
| Supported conversation languages | English and Hinglish |

The AI model interprets natural language requests and selects appropriate backend tools.

The model does not directly access or modify MongoDB.

### AI Responsibilities

- Understand customer intent
- Select relevant tools
- Request missing booking information
- Generate conversational responses
- Prepare appointment actions
- Retrieve salon-specific knowledge
- Offer human assistance

### Backend Responsibilities

- Validate tool arguments
- Retrieve operational information
- Check appointment availability
- Validate customer authorization
- Prepare pending actions
- Execute confirmed actions
- Prevent duplicate bookings
- Persist conversation state

### Function Calling Workflow

```mermaid
sequenceDiagram
    participant C as Customer
    participant F as React Frontend
    participant B as Spring Boot
    participant G as Gemini
    participant D as MongoDB

    C->>F: Send natural language message
    F->>B: Chat request
    B->>G: Conversation and tool definitions

    G-->>B: Function call

    B->>D: Retrieve operational data
    D-->>B: Database results

    B->>G: Function response
    G-->>B: Final conversational response

    B->>D: Save conversation state
    B-->>F: Chat response
    F-->>C: Display response
```

### AI Tool Capabilities

The AI assistant can use backend tools to:

- Retrieve active salon services
- Retrieve eligible stylists
- Check available appointment slots
- Prepare appointment bookings
- Retrieve verified appointment information
- Prepare appointment cancellations
- Check rescheduling availability
- Prepare appointment rescheduling
- Search salon knowledge
- Prepare human handover requests

Tool execution is controlled by the backend rather than the language model.

## 8. AI Conversation State Management

Chat sessions are persisted in MongoDB.

A conversation session maintains relevant information such as:

- Conversation history
- Session identifier
- Session expiration
- Pending appointment actions
- Verified appointment context
- Knowledge citations

The backend uses bounded conversation history to control context growth.

Session expiration prevents indefinitely retaining active conversation state.

Optimistic locking helps detect conflicting updates to the same chat session.

## 9. AI Action Confirmation Architecture

Appointment modifications use a two-stage workflow.

### Stage 1: Action Preparation

The AI assistant collects the required information and prepares a pending action.

No appointment is created, cancelled or rescheduled during this preparation stage.

### Stage 2: Action Confirmation

The customer reviews the proposed action and explicitly confirms or rejects it.

```mermaid
flowchart TD
    A[Customer Request] --> B[Gemini Interprets Intent]
    B --> C[Backend Prepares Action]
    C --> D[Display Action Details]

    D --> E{Customer Confirmation}

    E -->|Reject| F[Discard Pending Action]
    E -->|Confirm| G[Revalidate Action]

    G --> H{Validation Successful?}

    H -->|No| I[Return Conflict or Error]
    H -->|Yes| J[Execute Backend Transaction]

    J --> K[Persist Action Result]
    K --> L[Return Confirmation]
```

Supported appointment actions include:

- Create appointment
- Cancel appointment
- Reschedule appointment

Action status and recovery mechanisms help resolve uncertain outcomes without blindly repeating appointment modifications.

## 10. Appointment Management Security

Customers receive appointment management credentials after successful booking.

These credentials allow customers to securely access and manage their own appointments.

The backend stores a hash of the management token rather than storing the original token in plaintext.

### Verification Workflow

```mermaid
flowchart TD
    A[Customer Provides Appointment Credentials] --> B[Backend Retrieves Appointment]
    B --> C[Validate Management Token]
    C --> D{Credentials Valid?}

    D -->|No| E[Reject Request]
    D -->|Yes| F[Authorize Appointment Access]

    F --> G[View Appointment]
    F --> H[Cancel Appointment]
    F --> I[Reschedule Appointment]
```

For conversational appointment management, verified appointment context is associated with the chat session.

## 11. Retrieval-Augmented Generation Architecture

The RAG system enables the AI assistant to answer salon-specific questions using uploaded documents.

Examples include:

- Salon policies
- Frequently asked questions
- Service-related information
- Cancellation policies
- General salon information

### Supported Document Formats

| Format | Processing Method |
|---|---|
| PDF | Apache PDFBox |
| DOCX | Apache POI |
| TXT | UTF-8 text extraction |

### Document Ingestion Pipeline

```mermaid
flowchart TD
    A[Administrator Uploads Document] --> B[Validate File]
    B --> C[Calculate Content Hash]
    C --> D[Check Duplicate Document]
    D --> E[Extract Text]
    E --> F[Normalize Text]
    F --> G[Split into Chunks]
    G --> H[Generate Embeddings]
    H --> I[Store Knowledge Chunks]
    I --> J[Atlas Vector Search Index]
    J --> K[Document Ready]
```

### Document Processing States

- PROCESSING
- READY
- FAILED
- DELETING

Document metadata and knowledge chunks are stored in separate MongoDB collections.

Content hashing helps prevent duplicate document ingestion.

### RAG Configuration

| Parameter | Value |
|---|---|
| Embedding model | gemini-embedding-001 |
| Embedding dimensions | 768 |
| Chunk size | 1200 characters |
| Chunk overlap | 200 characters |
| Top K | 5 |
| Candidate count | 100 |
| Similarity metric | Cosine |
| Minimum similarity score | 0.65 |
| Vector index | knowledge_vector_index |

### Knowledge Retrieval Workflow

```mermaid
sequenceDiagram
    participant C as Customer
    participant B as Backend
    participant G as Gemini
    participant E as Embedding API
    participant V as Atlas Vector Search

    C->>B: Ask salon policy question
    B->>G: Customer message
    G-->>B: Knowledge search tool call

    B->>E: Generate query embedding
    E-->>B: Query vector

    B->>V: Vector similarity search
    V-->>B: Relevant knowledge chunks

    B->>G: Retrieved evidence
    G-->>B: Answer with source references

    B->>B: Validate citation identifiers
    B-->>C: Answer and citations
```

### Knowledge Grounding

The assistant receives retrieved document chunks as evidence.

Source identifiers are associated with the retrieved chunks so that answers can include citations.

The backend validates that referenced citation identifiers correspond to retrieved evidence.

Citation validation does not independently guarantee that every generated statement is semantically supported by its cited document.

When sufficient knowledge is unavailable, the assistant can offer human assistance.

### Operational Data Priority

The following information is retrieved from live database records:

- Current service prices
- Service durations
- Active stylists
- Stylist eligibility
- Appointment availability
- Existing appointment status

Uploaded documents are not treated as the authoritative source for live appointment availability or current operational pricing.

## 12. Human Handover Architecture

Human handover provides an alternative when automated assistance is insufficient.

Typical scenarios include:

- Customer requests human support
- Insufficient salon knowledge
- Customer complaints
- Special service requests
- Payment-related questions
- Appointment-related issues

### Handover Workflow

```mermaid
flowchart TD
    A[Customer Conversation] --> B[Identify Need for Human Support]
    B --> C[Prepare Handover Suggestion]
    C --> D[Request Customer Consent]

    D --> E{Customer Agrees?}

    E -->|No| F[Continue Conversation]
    E -->|Yes| G[Collect Contact Details]

    G --> H[Create Handover Request]
    H --> I[Administrator Dashboard]
    I --> J[Assign and Process Request]
    J --> K[Resolve Request]
```

### Handover Lifecycle

```mermaid
stateDiagram-v2
    [*] --> OPEN
    OPEN --> IN_PROGRESS
    IN_PROGRESS --> RESOLVED
    OPEN --> RESOLVED
    RESOLVED --> [*]
```

Administrators can review customer requests, assign responsibility and maintain staff notes.

## 13. Administrator Authentication Architecture

Administrator authentication uses Spring Security and server-side HTTP sessions.

### Security Components

- BCrypt password hashing
- Administrator role authorization
- HTTP session authentication
- HttpOnly session cookies
- Secure cookies in deployment
- CSRF protection
- Configured CORS policy
- Protected backend endpoints

### Login Workflow

```mermaid
sequenceDiagram
    participant A as Administrator
    participant F as React Frontend
    participant S as Spring Security
    participant D as MongoDB

    A->>F: Enter Email and Password
    F->>S: Retrieve CSRF Token
    S-->>F: CSRF Token

    F->>S: Login Request
    S->>D: Retrieve Administrator
    D-->>S: Administrator Record

    S->>S: Verify BCrypt Password
    S->>S: Establish Authenticated Session

    S-->>F: Session Cookie and Admin Details
    F-->>A: Display Dashboard
```

The frontend includes credentials in API requests.

Spring Security validates the authenticated session before granting access to protected administrator endpoints.

Logout invalidates the administrator session.

## 14. Daily and Weekly Appointment Architecture

The administrator calendar retrieves appointment and schedule information from the backend.

### Daily View

The daily view displays:

- Stylist working hours
- Available slots
- Booked appointments
- Scheduled breaks
- Weekly offs
- Holidays
- Completed appointments
- No-show appointments

Administrators can also create walk-in appointments and update appointment statuses.

### Weekly View

The weekly calendar groups appointments from Monday to Sunday.

Administrators can:

- Navigate between weeks
- Filter by stylist
- Review appointment status
- Identify salon holidays
- Open a selected day for detailed management

The calendar uses database-driven information and does not require AI generation.

## 15. AI Morning Briefing Architecture

The morning briefing converts operational salon statistics into a readable summary.

### Statistics Used

- Total appointments
- Confirmed appointments
- Completed appointments
- Cancelled appointments
- No-show appointments
- Expected revenue
- Working stylists
- Stylist workload
- Remaining appointment capacity
- Pending handover requests

```mermaid
flowchart TD
    A[Administrator Requests Briefing] --> B[Retrieve Daily Appointment Data]
    B --> C[Calculate Operational Statistics]
    C --> D[Prepare Structured AI Input]
    D --> E[Gemini Generates Summary]

    E --> F{Generation Successful?}

    F -->|Yes| G[Return AI Briefing]
    F -->|No| H[Return Deterministic Summary]
```

Operational statistics are calculated by backend services.

Gemini is responsible for summarization rather than calculating authoritative business statistics.

Morning briefings are generated on demand.

## 16. AI Appointment Reminder Architecture

The reminder module generates personalized messages for upcoming confirmed appointments.

### Supported Languages

- English
- Hindi
- Hinglish

### Reminder Workflow

```mermaid
flowchart TD
    A[Retrieve Upcoming Appointments] --> B[Select Appointment]
    B --> C[Select Language and Channel]
    C --> D[Generate Reminder Draft]
    D --> E[Administrator Reviews Message]
    E --> F[Edit or Copy Message]
    F --> G[Manually Send Reminder]
    G --> H[Confirm Manual Delivery]
    H --> I[Update Reminder History]
```

### Reminder Lifecycle

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> SENT
    DRAFT --> DISCARDED
    SENT --> [*]
    DISCARDED --> [*]
```

The administrator can open a generated reminder in WhatsApp or copy it for another communication channel.

The application does not automatically send WhatsApp, SMS or email messages.

The SENT status represents administrator-confirmed manual delivery.

## 17. Database Architecture

MongoDB Atlas stores application data and operational records.

The database contains logical collections for:

- Services
- Stylists
- Stylist schedules
- Holidays
- Appointments
- Slot reservations
- Chat sessions
- Pending AI action information
- Knowledge documents
- Knowledge chunks
- Human handover requests
- Administrator accounts
- Reminder logs

MongoDB is used for both operational data persistence and vector-based knowledge retrieval.

Detailed collection structures, relationships and indexes are documented separately in database-schema.md.

## 18. Deployment Architecture

The application is deployed using Vercel, Render and MongoDB Atlas.

```mermaid
flowchart TD
    U[Customer or Administrator Browser]

    U -->|HTTPS| V[Vercel Frontend]

    V -->|API Rewrite| R[Render Docker Backend]

    R -->|Database Connection| M[(MongoDB Atlas)]

    R -->|Generation API| G[Gemini 3.5 Flash Lite]

    R -->|Embedding API| E[Gemini Embedding 001]

    M --> VS[Atlas Vector Search]
```

### Deployment Services

| Component | Platform |
|---|---|
| Frontend | Vercel |
| Backend | Render |
| Database | MongoDB Atlas |
| Vector search | MongoDB Atlas |
| AI generation | Google Gemini |
| Embeddings | Google Gemini |
| Source control | GitHub |

### Frontend URL

https://glow-studio-ai.vercel.app

### Backend URL

https://glow-studio-backend-4qk8.onrender.com

### Backend Health Endpoint

https://glow-studio-backend-4qk8.onrender.com/api/health

### API Proxy

Vercel rewrites requests beginning with /api/ to the Render backend.

This provides same-origin API communication from the browser and supports the existing session-based authentication architecture.

React Router navigation is supported through the frontend fallback rewrite.

### Backend Containerization

The backend uses a multi-stage Docker build.

The build stage compiles the Spring Boot application using Java 25.

The runtime stage executes the packaged application using a Java runtime environment.

Sensitive configuration is supplied through deployment environment variables.

## 19. AI Performance Optimization

Initial deployment testing identified:

- Slow AI responses
- Intermittent HTTP 429 errors
- Intermittent HTTP 502 errors
- Slow backend startup after inactivity

The Gemini generation model was changed from Gemini 3.5 Flash to Gemini 3.5 Flash Lite.

### Observed Response Times

| Measurement | Before Model Change | After Model Change |
|---|---|---|
| Request 1 | 34.85 seconds | 1.29 seconds |
| Request 2 | 49.10 seconds | 2.63 seconds |
| Request 3 | Not measured | 1.46 seconds |
| Average | 41.98 seconds | 1.79 seconds |

Observed average latency reduction: approximately 95.7%.

These measurements represent a small sample of manual deployment requests and are not a controlled performance benchmark.

The latest observed requests returned HTTP 200 successfully.

The model change does not eliminate all possible provider errors, quota limits or hosting cold starts.

### Diagnostic Logging

The Gemini client includes diagnostic logging for:

- Configured generation model
- AI request duration
- Provider HTTP status codes
- Retry-After header when available
- Connection and timeout failures

API keys, customer messages and appointment credentials are not intentionally included in these diagnostic logs.

## 20. Error Handling and Reliability

The application includes mechanisms for handling:

- Invalid appointment requests
- Unavailable appointment slots
- Concurrent booking conflicts
- Expired chat sessions
- Invalid appointment credentials
- Unauthorized administrator requests
- CSRF validation failures
- AI provider errors
- Knowledge ingestion failures
- Insufficient retrieved knowledge
- Uncertain appointment action outcomes

The frontend displays appropriate error messages.

The application avoids blindly repeating appointment modifications when the actual transaction outcome is uncertain.

Deterministic fallback responses are available for morning briefings and appointment reminder generation.

## 21. Important Design Decisions

| Decision | Reason |
|---|---|
| Spring Boot backend | Structured business logic and validation |
| MongoDB Atlas | Operational persistence and vector search |
| Gemini native function calling | Controlled conversational tool execution |
| Transactional reservations | Prevent concurrent double bookings |
| Explicit action confirmation | Prevent unintended appointment modifications |
| RAG with citations | Support salon-specific knowledge responses |
| Server-side sessions | Centralized administrator authentication |
| Human handover | Handle requests requiring staff assistance |
| Manual reminder delivery | Avoid external messaging service costs |
| Flash Lite model | Improve observed latency and available API quota |
| Vercel API rewrites | Support same-origin API communication |

## 22. Current Limitations

- Render free-tier cold starts may delay initial requests.
- Gemini API usage is subject to provider quotas.
- AI-generated answers may occasionally require human verification.
- Appointment reminders are manually delivered.
- Morning briefings are generated on demand.
- Scanned documents without extractable text are not supported.
- Online payment processing is not implemented.
- The system currently supports a single salon.
- Automated test coverage and production security hardening are outside the current assignment scope.

## 23. Future Improvements

- Direct routing for simple service and price questions
- Improved AI rate-limit handling
- Automated appointment reminders
- Scheduled morning briefings
- Customer accounts
- Online payment integration
- Multi-branch salon management
- Advanced business analytics
- Voice-based appointment booking
- Improved observability and monitoring

## 24. Conclusion

Glow Studio AI combines traditional appointment management with conversational AI, retrieval-augmented generation and administrator intelligence.

The architecture separates AI interpretation from authoritative business operations.

Appointment validation, security, database transactions and operational decisions remain controlled by the backend.

This approach enables conversational customer assistance while maintaining structured and reliable appointment management.
