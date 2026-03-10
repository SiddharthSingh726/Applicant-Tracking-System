# Applicant Tracking System API (Java + Spring Boot)

REST-first ATS backend with JWT auth, resume parsing, candidate-job matching, and PostgreSQL persistence.

## Stack
- Java 21
- Spring Boot 3
- Spring Security (JWT, stateless)
- Spring Data JPA
- PostgreSQL
- Apache Tika (resume parsing)
- Optional free local AI via Ollama (LLM + embeddings)

## Prerequisites
- Java 21
- Maven 3.9+
- PostgreSQL running

## Environment Variables
Set these before running:

- `DB_URL` (example: `jdbc:postgresql://localhost:5432/postgres`)
- `DB_USERNAME`
- `DB_PASSWORD`
- `APP_JWT_SECRET` (at least 32 characters)
- Optional: `APP_JWT_EXPIRATION_MS` (default: `86400000`)
- Optional AI flags:
  - `APP_AI_ENABLED` (`true` / `false`, default `false`)
  - `APP_AI_OLLAMA_BASE_URL` (default `http://localhost:11434`)
  - `APP_AI_OLLAMA_CHAT_MODEL` (default `llama3.2:3b`)
  - `APP_AI_OLLAMA_EMBED_MODEL` (default `nomic-embed-text`)

PowerShell example:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/postgres"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your_password"
$env:APP_JWT_SECRET="replace-with-a-strong-secret-key-at-least-32-chars"
$env:APP_AI_ENABLED="true"
$env:APP_AI_OLLAMA_BASE_URL="http://localhost:11434"
$env:APP_AI_OLLAMA_CHAT_MODEL="llama3.2:3b"
$env:APP_AI_OLLAMA_EMBED_MODEL="nomic-embed-text"
```

## Run
```bash
mvn spring-boot:run
```

Base URL: `http://localhost:8080`
Web App UI: `http://localhost:8080/`

## Seed Data
On first startup (empty DB), seed records are inserted:
- Recruiter: `recruiter@ats.local` / `password123`
- Candidate: `candidate@ats.local` / `password123`

## Auth Endpoints
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me` (JWT required)

## Main API Endpoints
- `GET /api/health` (public)
- `GET /api/jobs`
- `GET /api/jobs/{jobId}`

Candidate (`ROLE_CANDIDATE`):
- `GET /api/candidate/profile`
- `PUT /api/candidate/profile`
- `POST /api/candidate/resumes/upload` (multipart `file`)
- `GET /api/candidate/resumes/latest`
- `GET /api/candidate/recommendations`
- `GET /api/candidate/jobs/{jobId}/ai-suggestion` (Ollama or fallback suggestions)
- `GET /api/candidate/applications`
- `POST /api/candidate/jobs/{jobId}/apply`

Recruiter (`ROLE_RECRUITER`):
- `GET /api/recruiter/companies`
- `GET /api/recruiter/jobs`
- `POST /api/recruiter/jobs`
- `GET /api/recruiter/jobs/{jobId}/matches`

## Quick JWT Flow (curl)

Login:
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"candidate@ats.local","password":"password123"}'
```

Use token:
```bash
curl http://localhost:8080/api/candidate/profile \
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```

## Web UI Usage
1. Open `http://localhost:8080/`.
2. Login with seeded accounts:
   - Candidate: `candidate@ats.local` / `password123`
   - Recruiter: `recruiter@ats.local` / `password123`
3. Use the browser interface for:
   - Candidate profile updates, resume upload, recommendations, and applying to jobs.
   - AI advice generation per recommended job (free local Ollama if enabled).
   - Recruiter job creation, recruiter jobs list, and candidate matching.

## Free AI Setup (Optional, No API Cost)
Install Ollama locally and pull free open models:

```bash
ollama pull llama3.2:3b
ollama pull nomic-embed-text
ollama serve
```

Then set `APP_AI_ENABLED=true` before running the app.
