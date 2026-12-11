
# Glow Studio AI — Intelligent Salon Booking Assistant

Glow Studio AI is an AI-powered full-stack salon booking and management platform designed to simplify customer appointment booking and daily salon operations.

Customers can book, cancel and reschedule appointments using a traditional booking interface or a conversational AI assistant. Salon administrators can manage services, stylists, schedules, appointments, knowledge documents and customer support through a centralized dashboard.

## Live Demo

- Live Application: https://glow-studio-ai.vercel.app
- AI Assistant: https://glow-studio-ai.vercel.app/chat
- Admin Login: https://glow-studio-ai.vercel.app/admin/login
- Backend: https://glow-studio-backend-4qk8.onrender.com
- Health Check: https://glow-studio-backend-4qk8.onrender.com/api/health

> The backend is hosted on Render's free tier. Initial requests may take longer when the server wakes up after inactivity.

## Problem Statement

Salon owners often manage appointments manually through phone calls, messages and appointment registers. This can result in scheduling conflicts, missed appointments, repetitive customer queries and inefficient daily operations.

Glow Studio AI addresses these problems through centralized appointment management, real-time availability checking and conversational AI assistance.

## Key Features

### Customer Features

- Online appointment booking
- Dynamic service and stylist selection
- Real-time appointment availability
- Appointment cancellation and rescheduling
- Secure appointment management credentials
- Conversational AI booking assistant
- English and Hinglish conversations
- Salon FAQ and policy assistance using RAG
- Human support handover
- Explicit confirmation before AI appointment actions

### Administrator Features

- Administrator authentication
- Service management
- Stylist management
- Stylist service eligibility configuration
- Working hours and break management
- Weekly off management
- Salon and stylist holiday management
- Daily appointment dashboard
- Weekly appointment calendar
- Walk-in appointment booking
- Appointment status management
- Knowledge document management
- Human handover management
- AI-generated morning briefings
- AI-generated appointment reminder drafts
- Reminder history and manual delivery tracking

## Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React, TypeScript, Vite |
| Backend | Java 25, Spring Boot 4.2.0 |
| Database | MongoDB Atlas |
| AI Model | Gemini 3.5 Flash Lite |
| AI Integration | Gemini Native Function Calling |
| Embedding Model | Gemini Embedding 001 |
| Vector Database | MongoDB Atlas Vector Search |
| RAG | Semantic Search and Evidence-Based Generation |
| Authentication | Spring Security, BCrypt, HTTP Sessions |
| API Communication | REST APIs, Axios |
| PDF Processing | Apache PDFBox |
| DOCX Processing | Apache POI |
| Containerization | Docker |
| Frontend Hosting | Vercel |
| Backend Hosting | Render |
| Version Control | Git, GitHub |

## System Architecture

```mermaid
flowchart TD
    C[Customer] --> F[React Frontend]
    A[Administrator] --> F
    F --> V[Vercel API Proxy]
    V --> B[Spring Boot Backend]
    B --> S[Spring Security]
    S --> L[Business Logic]
    S --> AI[AI Orchestration]
    L --> DB[(MongoDB Atlas)]
    AI --> G[Gemini 3.5 Flash Lite]
    AI --> T[Function Calling Tools]
    T --> L
    T --> R[RAG Knowledge Retrieval]
    R --> E[Gemini Embeddings]
    R --> VS[Atlas Vector Search]
    VS --> DB
```

The frontend handles user interaction, while the backend manages business logic, appointment validation, authentication, AI orchestration and database operations.

## Appointment Booking Workflow

1. The customer selects a salon service.
2. The system retrieves eligible stylists.
3. The customer selects a stylist and appointment date.
4. The backend calculates available appointment slots.
5. The customer selects a slot and provides contact details.
6. The backend validates the booking request.
7. The appointment and slot reservations are created within a MongoDB transaction.
8. The customer receives booking confirmation and management credentials.

## Double Booking Prevention

The appointment booking engine validates:

- Active salon services
- Stylist eligibility
- Working hours
- Weekly offs
- Scheduled breaks
- Salon holidays
- Stylist holidays
- Existing slot reservations
- Service duration
- Appointment booking window

Appointments use 15-minute reservation units.

A unique compound index on stylist ID and slot start time prevents multiple appointments from reserving the same stylist slot.

MongoDB transactions ensure that appointment creation and slot reservation operations are performed atomically.

## Conversational AI Assistant

The AI assistant uses Gemini 3.5 Flash Lite with native function calling to understand customer requests and interact with backend services.

### Available AI Tools

| Tool | Purpose |
|---|---|
| get_services | Retrieve active services, prices and durations |
| get_eligible_stylists | Retrieve stylists eligible for a selected service |
| get_availability | Retrieve available appointment slots |
| prepare_booking | Prepare a new appointment for confirmation |
| get_verified_appointment | Retrieve an authorized existing appointment |
| get_reschedule_availability | Retrieve alternative appointment slots |
| prepare_cancellation | Prepare appointment cancellation |
| prepare_reschedule | Prepare appointment rescheduling |
| search_knowledge | Retrieve relevant salon knowledge |
| prepare_handover | Prepare a human support request |

### AI Booking Workflow

```mermaid
sequenceDiagram
    participant C as Customer
    participant F as Frontend
    participant B as Backend
    participant G as Gemini
    participant D as MongoDB

    C->>F: Send natural language message
    F->>B: Chat request
    B->>G: Message and tool definitions
    G-->>B: Function call
    B->>D: Retrieve operational information
    D-->>B: Database results
    B->>G: Function response
    G-->>B: Customer response or action preparation
    B-->>F: Chat response
    F-->>C: Display response
```

The AI model does not directly modify appointment records.

Booking, cancellation and rescheduling operations require explicit customer confirmation and are executed through validated backend business logic.

## Retrieval-Augmented Generation (RAG)

The RAG system enables the assistant to answer salon-specific questions using uploaded knowledge documents.

Administrators can upload:

- Salon policies
- Frequently asked questions
- Price lists
- Other salon information

Supported file formats:

- PDF
- DOCX
- TXT

### Document Ingestion Pipeline

```mermaid
flowchart LR
    A[Document Upload] --> B[Text Extraction]
    B --> C[Text Chunking]
    C --> D[Embedding Generation]
    D --> E[MongoDB Atlas]
    E --> F[Vector Search Index]
```

### Knowledge Retrieval Pipeline

```mermaid
flowchart LR
    A[Customer Question] --> B[Query Embedding]
    B --> C[Vector Search]
    C --> D[Relevant Knowledge Chunks]
    D --> E[Gemini]
    E --> F[Answer with Citations]
```

### RAG Configuration

| Parameter | Value |
|---|---|
| Embedding model | gemini-embedding-001 |
| Embedding dimensions | 768 |
| Chunk size | 1200 characters |
| Chunk overlap | 200 characters |
| Similarity metric | Cosine similarity |
| Top K | 5 |
| Minimum similarity score | 0.65 |
| Vector index | knowledge_vector_index |

Current service prices and appointment availability are retrieved directly from the operational database rather than relying on potentially outdated knowledge documents.

## Human Handover

The AI assistant can offer human assistance when:

- A customer requests salon staff.
- Available knowledge is insufficient.
- A customer raises a complaint.
- A special service request requires staff assistance.
- An appointment or payment-related issue requires human attention.

A handover request is created after customer consent.

Handover lifecycle:

OPEN → IN_PROGRESS → RESOLVED

Administrators can review, assign and resolve handover requests through the dashboard.

## Administrator Dashboard

The administrator dashboard provides centralized access to salon operations.

### Daily and Weekly Calendar

- View appointments by date.
- Filter appointments by stylist.
- Identify available and occupied appointment slots.
- View scheduled breaks and holidays.
- Create walk-in appointments.
- Update appointment statuses.
- Review weekly appointment schedules.

### AI Morning Briefing

The system retrieves operational statistics from MongoDB and generates a readable daily summary using Gemini.

The briefing includes:

- Today's appointments
- Confirmed and completed appointments
- Expected revenue
- Stylist workload
- Busiest stylist
- Remaining appointment capacity
- Pending human handover requests

A deterministic fallback summary is available if AI generation fails.

### AI Appointment Reminders

Administrators can generate personalized reminder messages for upcoming appointments.

Supported languages:

- English
- Hindi
- Hinglish

Reminder messages can be reviewed, edited, copied and opened in WhatsApp for manual delivery.

Reminder lifecycle:

DRAFT → SENT or DISCARDED

The system records manual delivery confirmation and does not claim automatic message delivery.

## Authentication and Security

The application implements:

- Spring Security authentication
- BCrypt password hashing
- Server-side administrator sessions
- HttpOnly session cookies
- Secure cookies in deployment
- CSRF protection
- Role-based access control
- Protected administrator endpoints
- Secure appointment management tokens
- Environment-based secret configuration
- Explicit confirmation for AI appointment actions

## AI Performance Optimization

During initial deployment testing, the AI assistant experienced slow responses and intermittent HTTP 429 and 502 errors.

The generation model was changed from Gemini 3.5 Flash to Gemini 3.5 Flash Lite.

Observed manual testing results:

| Metric | Before Optimization | After Optimization |
|---|---|---|
| Request 1 | 34.85 seconds | 1.29 seconds |
| Request 2 | 49.10 seconds | 2.63 seconds |
| Request 3 | Not measured | 1.46 seconds |
| Average response time | 41.98 seconds | 1.79 seconds |



These results are based on a small sample of manual deployment requests and are not a controlled performance benchmark.

Gemini 3.5 Flash Lite was selected for its observed response speed and higher displayed free-tier request limits.

Diagnostic logging helps identify AI provider errors and request durations without exposing API keys or customer messages.

## Project Structure

```text
glow-studio-ai/
├── backend/
│   ├── src/
│   │   └── main/
│   │       ├── java/
│   │       │   └── com/glowstudio/backend/
│   │       │       ├── ai/
│   │       │       ├── controller/
│   │       │       ├── dto/
│   │       │       ├── model/
│   │       │       ├── repository/
│   │       │       ├── security/
│   │       │       └── service/
│   │       └── resources/
│   │           └── application.properties
│   ├── pom.xml
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── Dockerfile
│   └── .dockerignore
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── Pages/
│   │   ├── components/
│   │   ├── services/
│   │   ├── types/
│   │   ├── context/
│   │   ├── hooks/
│   │   └── utils/
│   ├── package.json
│   ├── package-lock.json
│   ├── vite.config.ts
│   └── vercel.json
├── docs/
├── .gitignore
└── README.md
```

## Local Installation

### Prerequisites

- Java 25
- Node.js and npm
- Git
- MongoDB Atlas account
- Google Gemini API key
- MongoDB Atlas Vector Search index

### 1. Clone the Repository

Clone this GitHub repository and navigate to the project root.

```powershell
cd glow-studio-ai
```

### 2. Backend Setup

Navigate to the backend directory.

```powershell
cd backend
```

Configure the required environment variables in PowerShell.

```powershell
$env:MONGODB_URI="your-mongodb-connection-uri"
$env:GEMINI_API_KEY="your-gemini-api-key"
$env:GEMINI_MODEL="gemini-3.5-flash-lite"
$env:GEMINI_EMBEDDING_MODEL="gemini-embedding-001"
$env:GEMINI_EMBEDDING_DIMENSIONS="768"
$env:SPRING_PROFILES_ACTIVE="dev"
$env:FRONTEND_ORIGIN="http://localhost:5173"
$env:SESSION_COOKIE_SECURE="false"
$env:ADMIN_BOOTSTRAP_ENABLED="false"
```

Start the backend.

```powershell
.\mvnw.cmd spring-boot:run
```

Backend URL:

http://localhost:8080

Health check:

http://localhost:8080/api/health

### 3. Frontend Setup

Open a separate terminal from the project root.

```powershell
cd frontend
npm ci
npm run dev
```

Frontend URL:

http://localhost:5173

The frontend uses http://localhost:8080/api as its default local API base URL.

### 4. MongoDB Atlas Setup

- Create or configure a MongoDB Atlas cluster.
- Configure database credentials and network access.
- Set the MongoDB connection URI.
- Configure the Atlas Vector Search index on the knowledge_chunks collection.

Vector index configuration:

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

Index name:

knowledge_vector_index

### 5. Administrator Account Setup

For a new database, create an initial administrator account using the bootstrap configuration.

```powershell
$env:ADMIN_BOOTSTRAP_ENABLED="true"
$env:ADMIN_NAME="Anjali"
$env:ADMIN_EMAIL="your-admin-email"

$securePassword = Read-Host "Enter admin password" -AsSecureString

$env:ADMIN_PASSWORD=[System.Net.NetworkCredential]::new("",$securePassword).Password

Remove-Variable securePassword
```

Start the backend to initialize the administrator account.

After account creation, stop the backend and disable the bootstrap configuration.

```powershell
$env:ADMIN_BOOTSTRAP_ENABLED="false"

Remove-Item Env:ADMIN_PASSWORD -ErrorAction SilentlyContinue
```

Restart the backend.

Administrator credentials should never be committed to GitHub.

### 6. Initial Salon Configuration

After logging into the administrator dashboard:

1. Create salon services with prices and durations.
2. Create stylists.
3. Assign eligible services to each stylist.
4. Configure working hours.
5. Configure breaks and weekly offs.
6. Add salon and stylist holidays.
7. Upload salon knowledge documents.

The booking interface retrieves its operational data dynamically from MongoDB.

## Build Instructions

### Backend Build

```powershell
cd backend
.\mvnw.cmd clean package -DskipTests
```

### Frontend Build

```powershell
cd frontend
npm run build
```

### Frontend Lint

```powershell
npm run lint
```

## Deployment

### Backend — Render

The backend is deployed using Docker.

Configuration:

- Root directory: backend
- Runtime: Docker
- Dockerfile: Dockerfile
- Health check: /api/health
- Environment variables configured through Render

Required deployment environment variables include:

- MONGODB_URI
- GEMINI_API_KEY
- GEMINI_MODEL
- GEMINI_EMBEDDING_MODEL
- GEMINI_EMBEDDING_DIMENSIONS
- SPRING_PROFILES_ACTIVE
- FRONTEND_ORIGIN
- SESSION_COOKIE_SECURE
- ADMIN_BOOTSTRAP_ENABLED

Deployment configuration:

```env
GEMINI_MODEL=gemini-3.5-flash-lite
GEMINI_EMBEDDING_MODEL=gemini-embedding-001
GEMINI_EMBEDDING_DIMENSIONS=768
SPRING_PROFILES_ACTIVE=dev
FRONTEND_ORIGIN=https://glow-studio-ai.vercel.app
SESSION_COOKIE_SECURE=true
ADMIN_BOOTSTRAP_ENABLED=false
```

### Frontend — Vercel

Configuration:

| Setting | Value |
|---|---|
| Framework | Vite |
| Root directory | frontend |
| Install command | npm ci |
| Build command | npm run build |
| Output directory | dist |

Frontend environment variable:

```env
VITE_API_URL=/api
```

Vercel uses API rewrites to forward frontend requests to the Render backend.

This also supports client-side React routing and same-origin API communication.

## Design Decisions

- Backend-controlled appointment operations instead of direct AI database access.
- Transactional slot reservations to prevent double booking.
- Native Gemini function calling for conversational workflows.
- RAG for salon-specific knowledge retrieval.
- Dynamic service and stylist configuration.
- Human handover when automated assistance is insufficient.
- Server-side administrator authentication.
- Explicit confirmation before appointment modifications.
- Manual reminder delivery to avoid external messaging service costs.
- Separation of frontend, backend and AI components.

## Current Limitations

- Render free-tier cold starts may delay initial requests.
- Gemini API functionality depends on provider availability and usage limits.
- Appointment reminders require manual delivery.
- Morning briefings are generated on demand.
- Scanned PDFs without extractable text are not supported.
- Online payments are not integrated.
- The application currently targets a single salon.
- Automated test coverage and production security hardening are outside the current assignment scope.

## Future Enhancements

- Automated appointment reminder delivery
- Scheduled morning briefings
- Online payment integration
- Customer accounts and appointment history
- Multi-branch salon management
- Advanced business analytics
- Voice-based appointment booking
- Direct routing for simple database queries
- Improved AI rate-limit handling



## Acknowledgements

- Spring Boot
- React
- Google Gemini
- MongoDB Atlas
- Vercel
- Render
