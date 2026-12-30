# JobFit

Evidence-based job description analyzer powered by GitHub repositories and OpenAI-compatible LLMs.

JobFit syncs public GitHub repositories, analyzes a target job description (JD) against actual project evidence, and generates a fit score, matched/missing skills, repository citations, a tailored cover letter draft, and likely technical interview questions.

## Live Demo

- **URL:** https://jobfit-pgig.onrender.com
- **Cold Start:** Hosted on Render's free tier; the first request after inactivity may take 30–60 seconds to wake up.
- **Demo Mode:** Existing analyses and synced repositories are publicly readable. Mutating actions (GitHub sync, new LLM analysis, deletion) are protected by a session-based `DEMO_PASSCODE`.

## Screenshots

### Dashboard
![Dashboard](docs/dashboard.png)

### Analysis Detail
![Analysis Detail](docs/analysis-detail.png)

## Key Features

- **GitHub Repository Sync:** Fetches non-fork public repositories via the GitHub API and stores metadata as evidence in the database.
- **Evidence-Based Fit Analysis:** Compares a job description against synced repositories to produce:
  - Fit Score (0–100)
  - Matched Skills & Missing / Gap Skills
  - GitHub Evidence Citations linking specific repositories to JD requirements
  - Tailored Cover Letter Draft
  - Likely Technical Interview Questions
- **Provider-Agnostic LLM Integration:** Uses an OpenAI-compatible `/chat/completions` client, allowing seamless switching between local models (e.g., Ollama) and cloud models (e.g., Gemini API) via environment variables.
- **Session-Based Demo Protection:** Locks write/API-consuming endpoints behind `DEMO_PASSCODE` while keeping read-only views accessible.

## Tech Stack

- **Backend:** Kotlin 2.4, Spring Boot 4.2, Spring Data JPA, Flyway
- **Frontend:** JTE (Java Template Engine)
- **Database:** MariaDB (local) / TiDB Cloud (production, MySQL-compatible)
- **LLM Integration:** Spring `RestClient` (`JdkClientHttpRequestFactory`) with OpenAI-compatible API (Ollama / Gemini)
- **Deployment:** Docker, Render

## Architecture

```mermaid
flowchart LR
    U[Browser / User] -->|HTTP + Session Passcode| APP[Spring Boot + JTE<br/>Docker on Render]
    APP -->|Sync Public Repos| GH[GitHub REST API]
    APP -->|JPA + Flyway| DB[(TiDB Cloud / MariaDB)]
    APP -->|OpenAI-compatible<br/>/chat/completions| LLM[Gemini API / Local Ollama]
```

## Technical Highlights

- **Local & Cloud LLM Parity:** Configured via `LLM_BASE_URL`, `LLM_API_KEY`, and `LLM_MODEL`, so local development runs against Ollama while production uses Gemini without code changes.
- **Dockerized JTE Runtime:** Unpacks the Spring Boot Fat JAR inside the Docker image and runs via standard classpath (`java -cp`) so JTE templates compile cleanly without Gradle plugin conflicts.
- **Schema Management:** Uses Flyway migrations (`src/main/resources/db/migration`) with Hibernate `ddl-auto: validate` for consistent schema state across local MariaDB and TiDB Cloud.

## Local Setup

### Prerequisites
- JDK 21
- MariaDB (or MySQL-compatible database)
- Ollama (for local LLM) or an OpenAI-compatible API key

### Run Locally
```bash
git clone https://github.com/jayIsThere/jobfit.git
cd jobfit
./gradlew bootRun
```

The application will be available at `http://localhost:8080`.

## Environment Variables

| Variable | Description | Default |
| :--- | :--- | :--- |
| `PORT` | Server port | `8080` |
| `DB_URL` | JDBC connection URL | `jdbc:mariadb://localhost:3306/jobfit?useUnicode=true&characterEncoding=utf8mb4` |
| `DB_USERNAME` | Database username | `jobfit_user` |
| `DB_PASSWORD` | Database password | `jobfit_password` |
| `GITHUB_USERNAME` | Default GitHub username for sync | `jayIsThere` |
| `GITHUB_TOKEN` | GitHub Personal Access Token (optional, avoids rate limits) | *(empty)* |
| `LLM_BASE_URL` | OpenAI-compatible API base URL | `http://localhost:11434/v1` |
| `LLM_API_KEY` | API key for the LLM provider | `ollama` |
| `LLM_MODEL` | Model name | `qwen2.5:3b` |
| `DEMO_PASSCODE` | Passcode to unlock write actions (empty = unlocked) | *(empty)* |
