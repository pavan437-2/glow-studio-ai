# Glow Studio AI — REST API Documentation

## 1. API Overview

Glow Studio AI exposes REST APIs through a Spring Boot backend.

The APIs support customer appointment booking, conversational AI, administrator authentication, salon configuration, knowledge retrieval and administrative operations.

## 2. Base URLs

### Local Development

http://localhost:8080/api

### Production Backend

https://glow-studio-backend-4qk8.onrender.com/api

### Production Frontend API Proxy

https://glow-studio-ai.vercel.app/api

The deployed React frontend communicates with the backend through Vercel API rewrites.

## 3. API Conventions

- Request format: JSON, except document uploads
- Response format: JSON for endpoints returning data
- Document upload format: multipart/form-data
- Appointment timestamps: UTC-based ISO 8601
- Salon time zone: Asia/Kolkata
- Authentication: Server-side HTTP sessions
- Authorization: Administrator role
- CSRF protection: Required for state-changing requests

## 4. API Categories

| Category | Purpose |
|---|---|
| Health | Backend availability |
| Authentication | Administrator login and session management |
| Services | Salon service configuration |
| Stylists | Stylist configuration and eligibility |
| Schedules | Working hours, breaks and weekly offs |
| Holidays | Salon and stylist closures |
| Availability | Available appointment slots |
| Appointments | Booking and appointment management |
| Chat | Conversational AI and action confirmation |
| Knowledge | Document ingestion and management |
| Handover | Human support requests |
| Calendar | Daily and weekly appointment management |
| Briefing | AI-generated operational summaries |
| Reminders | Appointment reminder drafts and history |

## 5. Authentication and CSRF Protection

Administrator authentication uses Spring Security and HTTP sessions.

The application uses an HttpOnly session cookie named GLOW_SESSION.

The frontend retrieves a CSRF token before submitting state-changing requests.

### Authentication Endpoints

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/auth/csrf | Public |
| POST | /api/auth/login | Public |
| GET | /api/auth/me | Administrator |
| POST | /api/auth/logout | Administrator |

### Retrieve CSRF Token

GET /api/auth/csrf

Example response:

```json
{
  "headerName": "X-CSRF-TOKEN",
  "parameterName": "_csrf",
  "token": "<csrf-token>"
}
```

The returned token must be included in the specified request header for state-changing requests.

### Administrator Login

POST /api/auth/login

Example request:

```json
{
  "email": "admin@example.com",
  "password": "<administrator-password>"
}
```

Example response:

```json
{
  "id": "admin_001",
  "name": "Anjali",
  "email": "admin@example.com",
  "role": "ADMIN",
  "authenticated": true
}
```

Successful authentication establishes an administrator session.

A new CSRF token should be retrieved after authentication.

### Get Current Administrator

GET /api/auth/me

Returns the currently authenticated administrator.

An unauthenticated request returns HTTP 401.

### Administrator Logout

POST /api/auth/logout

Invalidates the administrator session.

Successful response: HTTP 204 No Content.

### Authentication Workflow

```mermaid
sequenceDiagram
    participant F as Frontend
    participant B as Backend
    participant D as MongoDB

    F->>B: GET /api/auth/csrf
    B-->>F: CSRF token
    F->>B: POST /api/auth/login
    B->>D: Retrieve administrator
    D-->>B: Administrator record
    B->>B: Verify BCrypt password
    B-->>F: Session cookie and admin details
    F->>B: GET /api/auth/csrf
    B-->>F: New CSRF token
    F->>B: Request protected API
    B-->>F: Authorized response
```

## 6. Health Check API

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/health | Public |

Used to verify that the backend application is available.

Production health check:

https://glow-studio-backend-4qk8.onrender.com/api/health

A successful health response does not independently verify every external dependency or AI operation.

## 7. Service Management APIs

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/services/active | Public |
| GET | /api/services | Administrator |
| POST | /api/services | Administrator |
| PUT | /api/services/{serviceId} | Administrator |

### Retrieve Active Services

GET /api/services/active

Returns services currently available for customer booking.

Illustrative response:

```json
[
  {
    "id": "service_001",
    "name": "Haircut",
    "description": "Professional haircut",
    "durationMinutes": 30,
    "price": 500,
    "active": true
  }
]
```

### Create Service

POST /api/services

Illustrative request:

```json
{
  "name": "Haircut",
  "description": "Professional haircut",
  "durationMinutes": 30,
  "price": 500,
  "active": true
}
```

### Update Service

PUT /api/services/{serviceId}

Updates service configuration.

Service information is retrieved dynamically from MongoDB.

The exact activation and deactivation operations should be checked against the current service controller.

## 8. Stylist Management APIs

| Method | Endpoint | Access |
|---|---|---|
| GET | /api/stylists/eligible | Public |
| GET | /api/stylists | Administrator |
| POST | /api/stylists | Administrator |
| PUT | /api/stylists/{stylistId} | Administrator |

### Retrieve Eligible Stylists

GET /api/stylists/eligible?serviceId=service_001

Returns active stylists who are eligible to perform the selected service.

Illustrative response:

```json
[
  {
    "id": "stylist_001",
    "name": "Priya",
    "active": true
  }
]
```

### Create Stylist

POST /api/stylists

Creates a stylist profile and associated service eligibility configuration.

### Update Stylist

PUT /api/stylists/{stylistId}

Updates stylist details and eligible services.

Stylist eligibility is validated again during appointment booking.

## 9. Schedule Management APIs

Base endpoint:

/api/schedules

Access: Administrator

The schedule management module supports:

- Retrieve stylist schedules
- Configure working days
- Configure working hours
- Configure scheduled breaks
- Configure weekly offs
- Update existing schedules

Logical schedule information:

```json
{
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

This example describes the logical schedule information.

Exact endpoint suffixes and request field names depend on the current schedule controller and DTOs.

## 10. Holiday Management APIs

Base endpoint:

/api/holidays

Access: Administrator

The holiday management module supports:

- Retrieve configured holidays
- Create salon-wide holidays
- Create stylist-specific holidays
- Update holiday information where supported
- Remove holidays

Logical holiday information:

```json
{
  "date": "2026-12-25",
  "stylistId": null,
  "reason": "Christmas holiday"
}
```

A salon-wide holiday blocks appointment availability for the entire salon.

A stylist-specific holiday blocks availability for the affected stylist.

Exact request fields and operation paths should be checked against the holiday controller.

## 11. Appointment Availability API

GET /api/availability

Access: Public

Example request:

```text
/api/availability?serviceId=service_001&stylistId=stylist_001&date=2026-12-15
```

### Query Parameters

| Parameter | Description |
|---|---|
| serviceId | Selected service |
| stylistId | Selected stylist |
| date | Requested appointment date |

The availability engine considers:

- Service duration
- Stylist eligibility
- Working hours
- Weekly offs
- Scheduled breaks
- Holidays
- Existing reservations
- Current time
- Booking window

Availability is calculated dynamically.

A returned available slot is not a guaranteed reservation until the booking transaction succeeds.

## 12. Customer Appointment APIs

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/appointments | Create appointment |
| POST | /api/appointments/{id}/lookup | Retrieve authorized appointment |
| POST | /api/appointments/{id}/availability | Retrieve rescheduling availability |
| POST | /api/appointments/{id}/cancel | Cancel appointment |
| POST | /api/appointments/{id}/reschedule | Reschedule appointment |

These endpoints are publicly accessible at the HTTP authorization layer.

Existing appointment operations require valid appointment management credentials.

### Create Appointment

POST /api/appointments

Illustrative request:

```json
{
  "customerName": "Demo Customer",
  "customerPhone": "9000000000",
  "customerEmail": "customer@example.com",
  "serviceId": "service_001",
  "stylistId": "stylist_001",
  "startTime": "2026-12-15T04:30:00Z",
  "notes": ""
}
```

The backend validates the request and creates the appointment using transactional slot reservations.

The successful response includes appointment information and management credentials.

### Retrieve Appointment

POST /api/appointments/{id}/lookup

Requires the appointment identifier and valid management token.

Returns authorized appointment details.

### Retrieve Rescheduling Availability

POST /api/appointments/{id}/availability

Requires valid appointment management credentials and the requested date.

Returns available replacement slots.

### Cancel Appointment

POST /api/appointments/{id}/cancel

The backend:

1. Validates appointment credentials.
2. Validates appointment status and cancellation eligibility.
3. Updates the appointment status.
4. Releases associated reservations.
5. Returns the cancellation outcome.

### Reschedule Appointment

POST /api/appointments/{id}/reschedule

The backend:

1. Validates appointment credentials.
2. Validates the requested replacement slot.
3. Updates slot reservations transactionally.
4. Updates appointment timing.
5. Returns the rescheduling outcome.

### Appointment Security

Management tokens must not be exposed in public logs or documentation.

The backend stores a hash of the management token rather than the original plaintext token.

## 13. AI Chat APIs

Base endpoint:

/api/chat

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/chat/message | Send conversational message |
| POST | /api/chat/confirm | Confirm pending appointment action |
| POST | /api/chat/reject | Reject pending appointment action |
| POST | /api/chat/action-status | Retrieve action execution outcome |
| POST | /api/chat/verify-appointment | Verify existing appointment credentials |
| POST | /api/chat/recover-credentials | Recover or rotate appointment credentials |

### Send Chat Message

POST /api/chat/message

Example request:

```json
{
  "sessionId": null,
  "message": "What services do you offer?"
}
```

A null session identifier starts a new conversation.

Subsequent requests include the session identifier returned by the backend.

Illustrative response:

```json
{
  "sessionId": "<conversation-session-id>",
  "reply": "We offer haircuts, hair coloring, facials and beard trimming.",
  "pendingAction": null,
  "citations": [],
  "handoverSuggestion": null
}
```

The response may contain a pending appointment action, knowledge citations or a human handover suggestion.

### Confirm Pending Action

POST /api/chat/confirm

The request identifies the conversation and prepared action.

The backend validates the action before executing it.

Supported actions:

- CREATE_BOOKING
- CANCEL_BOOKING
- RESCHEDULE_BOOKING

### Reject Pending Action

POST /api/chat/reject

Rejects the prepared action without modifying the appointment.

### Retrieve Action Status

POST /api/chat/action-status

Checks the recorded outcome of a previously prepared or executed action.

This is useful when the frontend cannot determine whether an operation succeeded.

### Verify Appointment

POST /api/chat/verify-appointment

Verifies appointment management credentials and establishes authorized appointment context for the conversation.

### Recover Appointment Credentials

POST /api/chat/recover-credentials

Supports controlled credential recovery or rotation through the existing authorized action workflow.

### AI Action Workflow

```mermaid
sequenceDiagram
    participant C as Customer
    participant F as Frontend
    participant B as Backend
    participant G as Gemini
    participant D as MongoDB

    C->>F: Request appointment
    F->>B: POST /api/chat/message
    B->>G: Interpret request
    G-->>B: Prepare booking tool
    B-->>F: Pending action
    F-->>C: Display confirmation
    C->>F: Confirm action
    F->>B: POST /api/chat/confirm
    B->>D: Execute booking transaction
    D-->>B: Transaction result
    B-->>F: Appointment confirmation
```

The AI model cannot directly create or modify appointments.

## 14. Knowledge Management APIs

Base endpoint:

/api/knowledge/documents

Access: Administrator

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/knowledge/documents | List knowledge documents |
| POST | /api/knowledge/documents | Upload knowledge document |
| GET | /api/knowledge/documents/{documentId} | Retrieve document metadata |
| GET | /api/knowledge/documents/{documentId}/chunks | Retrieve document chunks |
| DELETE | /api/knowledge/documents/{documentId} | Delete document and associated chunks |

### Upload Knowledge Document

POST /api/knowledge/documents

Content-Type: multipart/form-data

### Form Fields

| Field | Type | Description |
|---|---|---|
| file | File | PDF, DOCX or TXT document |
| title | String | Document title |
| documentType | Enum | Knowledge category |

Supported document types:

- PRICE_LIST
- POLICY
- FAQ
- OTHER

Maximum file size: 5 MB.

Successful creation returns HTTP 201.

### Document Processing Workflow

```mermaid
flowchart TD
    A[Upload Document] --> B[Validate File]
    B --> C[Extract Text]
    C --> D[Generate Chunks]
    D --> E[Generate Embeddings]
    E --> F[Store in MongoDB]
    F --> G[Document Ready]
```

### Delete Knowledge Document

DELETE /api/knowledge/documents/{documentId}

Removes the document and associated knowledge chunks.

Successful response: HTTP 204 No Content.

### Knowledge Retrieval

Customer knowledge retrieval is performed internally through the AI assistant's search_knowledge tool.

The retrieval service generates query embeddings and searches the MongoDB Atlas vector index.

Development-only diagnostic endpoints are not part of the supported public API.

## 15. Human Handover APIs

### Customer Endpoint

| Method | Endpoint | Access |
|---|---|---|
| POST | /api/handover | Public |

Creates a human assistance request after customer consent.

Logical request information includes:

- Conversation session identifier
- Customer name
- Customer phone number
- Optional email address
- Handover reason
- Request summary
- Customer consent

### Administrator Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/admin/handovers | List handover requests |
| GET | /api/admin/handovers/stats | Retrieve handover statistics |
| GET | /api/admin/handovers/{requestId} | Retrieve request details |
| PATCH | /api/admin/handovers/{requestId}/status | Update handover status |

### Supported Statuses

- OPEN
- IN_PROGRESS
- RESOLVED

### Supported Reasons

- CUSTOMER_REQUEST
- INSUFFICIENT_KNOWLEDGE
- SPECIAL_SERVICE_REQUEST
- PAYMENT_ISSUE
- COMPLAINT
- APPOINTMENT_ISSUE
- OTHER

### Filter Requests

GET /api/admin/handovers?status=OPEN

Returns handover requests matching the selected status.

Administrator operations require an authenticated administrator session.

## 16. Administrator Appointment APIs

Base endpoint:

/api/admin/appointments

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/admin/appointments/day-view | Daily appointment calendar |
| GET | /api/admin/appointments/week-view | Weekly appointment calendar |
| GET | /api/admin/appointments/{id} | Appointment details |
| PATCH | /api/admin/appointments/{id}/status | Update appointment status |
| POST | /api/admin/appointments/walk-in | Create walk-in appointment |

All endpoints require administrator authentication.

### Daily Appointment View

GET /api/admin/appointments/day-view?date=2026-12-15

Optional stylist filter:

```text
/api/admin/appointments/day-view?date=2026-12-15&stylistId=stylist_001
```

The response contains:

- Selected date
- Salon time zone
- Slot duration
- Salon closure information
- Appointment statistics
- Stylist schedules
- Slot statuses
- Appointment records

### Weekly Appointment View

GET /api/admin/appointments/week-view?date=2026-12-15

Optional stylist filter:

```text
/api/admin/appointments/week-view?date=2026-12-15&stylistId=stylist_001
```

The response contains:

- Week start date
- Week end date
- Salon time zone
- Weekly appointment statistics
- Seven daily appointment groups
- Salon holiday information

The calendar uses Monday as the beginning of the week.

### Update Appointment Status

PATCH /api/admin/appointments/{id}/status

Supported appointment statuses include:

- CONFIRMED
- COMPLETED
- CANCELLED
- NO_SHOW

The backend validates status transitions and appointment timing.

### Create Walk-In Appointment

POST /api/admin/appointments/walk-in

Uses the existing appointment booking engine.

Walk-in appointments are subject to service eligibility, availability and reservation validation.

## 17. AI Morning Briefing APIs

Base endpoint:

/api/admin/briefing

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/admin/briefing/stats | Retrieve operational statistics |
| POST | /api/admin/briefing/generate | Generate morning briefing |

Access: Administrator

### Retrieve Statistics

GET /api/admin/briefing/stats

Returns information including:

- Today's appointments
- Confirmed appointments
- Completed appointments
- Cancelled appointments
- No-show appointments
- Expected revenue
- Working stylists
- Busiest stylist
- Remaining available slot units
- Open handovers
- In-progress handovers
- Stylist workload

### Generate Morning Briefing

POST /api/admin/briefing/generate

The backend calculates operational statistics and provides them to Gemini for summarization.

Illustrative response structure:

```json
{
  "stats": {},
  "summary": "Glow Studio has five appointments scheduled today.",
  "aiGenerated": true,
  "message": "Morning briefing generated.",
  "generatedAt": "2026-12-15T04:30:00Z"
}
```

The stats object is abbreviated in this example.

A deterministic fallback summary is returned when AI generation fails.

The briefing is generated on demand rather than through an automated scheduler.

## 18. Appointment Reminder APIs

Base endpoint:

/api/admin/reminders

Access: Administrator

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/admin/reminders/upcoming | Upcoming appointments |
| GET | /api/admin/reminders/stats | Reminder statistics |
| GET | /api/admin/reminders | Reminder history |
| GET | /api/admin/reminders/{reminderId} | Reminder details |
| POST | /api/admin/reminders/generate | Generate reminder draft |
| PATCH | /api/admin/reminders/{reminderId}/message | Edit reminder |
| PATCH | /api/admin/reminders/{reminderId}/mark-sent | Confirm manual delivery |
| PATCH | /api/admin/reminders/{reminderId}/discard | Discard reminder |

### Retrieve Upcoming Appointments

GET /api/admin/reminders/upcoming?days=2

The days parameter supports values from 1 to 30.

Returns upcoming confirmed appointments within the selected calendar-date window.

### Generate Reminder Draft

POST /api/admin/reminders/generate

Example request:

```json
{
  "appointmentId": "appointment_001",
  "language": "HINGLISH",
  "channel": "WHATSAPP"
}
```

Supported languages:

- ENGLISH
- HINDI
- HINGLISH

Supported channels:

- WHATSAPP
- SMS
- EMAIL
- OTHER

The backend retrieves appointment information and generates a personalized reminder.

A deterministic message is available when Gemini generation fails.

### Edit Reminder Message

PATCH /api/admin/reminders/{reminderId}/message

Example request:

```json
{
  "message": "Hi! This is a reminder about your appointment tomorrow at Glow Studio."
}
```

Only valid reminder drafts can be edited.

### Mark Reminder as Sent

PATCH /api/admin/reminders/{reminderId}/mark-sent

Example request:

```json
{
  "channel": "WHATSAPP",
  "sentManually": true
}
```

The administrator must explicitly confirm that the reminder was sent manually.

The backend records the delivery confirmation and administrator information.

### Discard Reminder

PATCH /api/admin/reminders/{reminderId}/discard

Discards an existing reminder draft.

### Reminder History

GET /api/admin/reminders

Optional filters:

```text
/api/admin/reminders?status=SENT
```

```text
/api/admin/reminders?appointmentId=appointment_001
```

Supported statuses:

- DRAFT
- SENT
- DISCARDED

The application does not automatically send WhatsApp, SMS or email messages.

## 19. HTTP Status Codes

| Status Code | Meaning |
|---|---|
| 200 | Successful request |
| 201 | Resource created |
| 204 | Successful operation without response body |
| 400 | Invalid request or validation failure |
| 401 | Authentication required or invalid credentials |
| 403 | Access denied or CSRF validation failure |
| 404 | Resource not found |
| 409 | Booking conflict or invalid concurrent state |
| 413 | Uploaded file exceeds allowed size |
| 429 | AI provider rate limit |
| 500 | Unexpected backend error |
| 502 | Upstream AI provider or gateway failure |
| 503 | Service temporarily unavailable |
| 504 | Gateway timeout |

Not every endpoint returns every listed status code.

Error response bodies may differ depending on whether the response originates from Spring Boot, Spring Security, the AI provider or the hosting gateway.

## 20. API Security

The API implements the following protections:

- Administrator authentication
- Role-based authorization
- BCrypt password hashing
- HTTP session management
- HttpOnly session cookies
- Secure production cookies
- CSRF validation
- Configured CORS policy
- Backend request validation
- Appointment management token verification
- Explicit AI action confirmation
- Transactional appointment reservations

Public access to booking and chat endpoints does not grant access to protected administrator operations.

## 21. Frontend API Integration

The React frontend uses Axios for API communication.

### Local Configuration

```env
VITE_API_URL=http://localhost:8080/api
```

### Production Configuration

```env
VITE_API_URL=/api
```

The Axios client:

- Includes session credentials
- Retrieves and caches CSRF tokens
- Attaches CSRF headers to state-changing requests
- Handles authentication failures
- Clears invalid CSRF tokens
- Avoids automatically repeating appointment modifications

### Configured Frontend Timeouts

| Operation | Timeout |
|---|---|
| Default API request | 30 seconds |
| CSRF token retrieval | 15 seconds |
| AI chat message | 180 seconds |
| Chat action confirmation | 60 seconds |
| Chat action rejection | 60 seconds |
| Chat action status | 60 seconds |
| AI morning briefing | 90 seconds |
| AI reminder generation | 90 seconds |

These are client-side timeout settings.

Hosting gateways and upstream providers may impose shorter limits.

## 22. API Testing

### Public API Tests

- Backend health check
- Retrieve active services
- Retrieve eligible stylists
- Retrieve appointment availability
- Create appointment
- Retrieve authorized appointment
- Cancel appointment
- Reschedule appointment
- Send AI chat message
- Confirm or reject AI action
- Submit human handover request

### Administrator API Tests

- Retrieve CSRF token
- Administrator login
- Retrieve authenticated administrator
- Service management
- Stylist management
- Schedule management
- Holiday management
- Daily appointment view
- Weekly appointment view
- Walk-in booking
- Appointment status updates
- Knowledge document upload
- Knowledge document deletion
- Handover management
- Morning briefing generation
- Reminder draft generation
- Reminder editing
- Manual delivery confirmation
- Administrator logout

### Negative Test Scenarios

- Invalid administrator credentials
- Unauthenticated administrator API request
- Missing CSRF token
- Invalid appointment management token
- Duplicate appointment reservation
- Invalid stylist eligibility
- Booking during a holiday
- Booking during a scheduled break
- Invalid appointment status transition
- Expired conversation session
- Duplicate knowledge document upload
- Unsupported document format
- AI provider rate limit
- AI provider connection failure

This section describes recommended manual test scenarios.

It does not represent an automated test suite or formal test report.

## 23. API Reliability

Appointment creation, cancellation and rescheduling are controlled by backend services.

MongoDB transactions and unique reservation indexes protect appointment integrity.

The application avoids automatically repeating write operations when their actual outcomes are uncertain.

AI generation uses Gemini 3.5 Flash Lite.

Diagnostic logging records AI request durations and provider status codes.

Morning briefing and reminder generation include deterministic fallback responses.

## 24. Current API Limitations

- Free-tier hosting cold starts
- Gemini provider rate limits
- No automatic external reminder delivery
- No online payment integration
- No public customer account system
- No formal versioned API contract
- No generated OpenAPI or Swagger specification in the current documentation
- Automated testing and production security hardening are outside the current assignment scope

## 25. Documentation Notes

The request and response examples in this document use fictional identifiers and customer information.

Some examples are intentionally abbreviated.

Java controller mappings and request/response DTOs are the authoritative API contract.

Schedule, holiday and other operational request schemas should be verified against their current controller and DTO implementations before treating this document as an exact integration specification.

## 26. Conclusion

The Glow Studio AI REST API provides a structured communication layer between the React frontend, Spring Boot business logic, MongoDB Atlas and Gemini AI.

The backend remains responsible for authorization, appointment validation, transaction management and operational data integrity.

AI functionality enhances customer interaction and administrative productivity without directly controlling database modifications.
