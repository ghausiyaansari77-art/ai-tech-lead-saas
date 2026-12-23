<div align="center">

# AI Tech Lead

### AI-Powered Code Intelligence & Engineering Review Platform

An end-to-end developer platform that combines static code analysis,
generative AI, containerized code execution, and GitHub repository
intelligence to deliver actionable engineering feedback.

[![Live Demo](https://img.shields.io/badge/Live_Demo-Available-00C853?style=for-the-badge)](https://ai-tech-lead-saas.vercel.app/)
![Tests](https://img.shields.io/badge/Tests-40%2F40_Passed-success?style=for-the-badge)
![Languages](https://img.shields.io/badge/Languages-10-blue?style=for-the-badge)

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.1-6DB33F?style=flat-square&logo=springboot)
![React](https://img.shields.io/badge/React-Frontend-61DAFB?style=flat-square&logo=react)
![MongoDB](https://img.shields.io/badge/MongoDB-Atlas-47A248?style=flat-square&logo=mongodb)
![Docker](https://img.shields.io/badge/Docker-Sandbox-2496ED?style=flat-square&logo=docker)
![Gemini](https://img.shields.io/badge/Gemini-Generative_AI-4285F4?style=flat-square&logo=google)

**[Live Application](https://ai-tech-lead-saas.vercel.app/) · [Backend API](https://ai-tech-lead-backend.onrender.com) · [API Specification](https://ai-tech-lead-backend.onrender.com/api/docs/openapi.json)**

</div>

---

## Overview

AI Tech Lead is a full-stack, AI-powered code review SaaS application
designed to help developers evaluate code quality, identify potential
security issues, understand algorithmic complexity, and improve
software maintainability.

Unlike a standalone AI chatbot, the platform integrates multiple
engineering analysis mechanisms into a unified review workflow:

- Rule-based static code analysis
- AI-assisted engineering feedback
- Docker-based local runtime evaluation
- GitHub repository analysis
- Project-level engineering analytics
- Persistent review history and downloadable reports

The project demonstrates practical software engineering across
backend architecture, frontend development, API integration,
authentication, application security, automated testing, and
cloud deployment.

---

## Engineering Highlights

| Metric | Verified Result |
|---|---:|
| Supported programming languages | 10 |
| Automated tests | 40 |
| Automated test pass rate | 100% (40/40) |
| Test failures | 0 |
| Test errors | 0 |
| Recorded development and demo reviews | 154+ |
| GitHub repositories successfully reviewed in a validation run | 6 |
| Successful file-level reviews in that validation run | 34 |
| Failed file-level reviews in that validation run | 0 |
| GitHub token encryption | AES-256-GCM |
| Maximum Gemini request attempts | 3 |
| Cloud-hosted application components | 2 |

These measurements are based on development testing, automated
test results, and observed application activity. They do not
represent external customer adoption or production-scale benchmarks.

---

## Key Features

### 1. AI-Powered Code Review

Integrates Google Gemini to generate structured engineering feedback:

- AI-based code quality scoring
- Potential bug identification
- Heuristic security analysis
- Refactoring recommendations
- Improved code generation
- Plain-English code explanations
- Estimated time and space complexity
- Engineering feedback and improvement suggestions

Developers can compare original and AI-refactored implementations
and copy suggested improvements directly from the interface.

### 2. Static Code Analysis

A lightweight, rule-based analysis engine evaluates source code
independently of the AI-generated review.

Analysis includes:

- Loop and nesting detection
- Heuristic time complexity estimation
- Code maintainability evaluation
- Potential performance concerns
- Security-related patterns
- Static code quality scoring

Static analysis and AI analysis are presented separately to provide
visibility into different evaluation mechanisms.

### 3. Multi-Language Code Execution

The local Docker-based execution engine supports 10 programming
languages:

| Language | Supported |
|---|---|
| Java | Yes |
| Python | Yes |
| JavaScript | Yes |
| TypeScript | Yes |
| C | Yes |
| C++ | Yes |
| Go | Yes |
| Kotlin | Yes |
| C# | Yes |
| PHP | Yes |

The execution engine supports compilation or interpretation,
runtime output collection, execution status reporting, and
timeout handling.

Runtime execution is available in the local Docker-enabled
environment and intentionally disabled in the public cloud demo.

### 4. GitHub Repository Intelligence

Developers can connect their GitHub accounts and review accessible
repositories directly from the platform.

The integration supports:

- GitHub App user authorization
- Repository discovery and selection
- Source file retrieval
- Automated file-level analysis
- Repository review summaries
- Successful and failed review tracking
- GitHub connection and disconnection

The GitHub App uses read-only repository contents and metadata
permissions, avoiding unnecessary repository write access.

### 5. Engineering Analytics Dashboard

The dashboard provides a centralized developer workspace with:

- Project creation and organization
- Total project count
- Total review count
- Average code quality score
- Historical review performance charts
- GitHub connection status
- Project-specific review history

### 6. Exportable Engineering Reports

Code review results can be exported as Markdown reports containing:

- Review metadata
- Code quality scores
- Execution status
- Complexity estimates
- AI-generated engineering feedback
- Refactoring recommendations
- Improved source code

---

---

## Application Screenshots

### 1. Authentication — Login & Signup
Secure authentication interface powered by JWT and BCrypt.

<img width="500"  alt="Screenshot 2026-12-23 201941" src="https://github.com/user-attachments/assets/c45b968d-c39b-456b-834b-f3f654d50a06" />


### 2. Engineering Analytics Dashboard
Centralized workspace displaying project metrics, review history,
code quality scores, and performance trends.

<img width="500"  alt="Screenshot 2026-12-23 202143" src="https://github.com/user-attachments/assets/cd09a9d5-df9d-48e3-b1ca-aff2d4430fdb" />


### 3. Multi-Language Code Editor
Source code submission interface supporting 10 programming languages.

<img width="500"  alt="Screenshot 2026-12-23 202257" src="https://github.com/user-attachments/assets/2870e4a7-57e8-4657-95da-1813ece6a321" />


### 4. Code Quality & Static Analysis
Code quality scoring, complexity estimation, and engineering metrics.

<img width="500"  alt="Screenshot 2026-12-23 202500" src="https://github.com/user-attachments/assets/05245525-1c62-47e9-85a6-7d392c882d7e" />


### 5. AI Engineering Insights
Gemini-powered code explanations, heuristic security analysis,
complexity estimates, and refactoring recommendations.

<img width="500"  alt="Screenshot 2026-12-23 202823" src="https://github.com/user-attachments/assets/52d34bea-3d93-4f64-8b8d-ce67e9605b06" />

### 6. Before vs. After Code Refactoring
Side-by-side comparison of original and AI-improved source code.

<img width="500"  alt="Screenshot 2026-12-23 202623" src="https://github.com/user-attachments/assets/be65a3fa-9cf5-4b81-b8d6-95f5ae95562a" />

### 7. GitHub Repository Integration
GitHub account authorization, repository selection, and
automated source code reviews.

<img width="500"  alt="Screenshot 2026-12-23 203341" src="https://github.com/user-attachments/assets/337de9e6-7722-418d-a64b-e0fa23d6bb65" />


### 8. Repository Review Results
File-level analysis with successful and failed review statistics.

<img width="500"  alt="Screenshot 2026-12-23 203518" src="https://github.com/user-attachments/assets/c13b2788-26cd-485c-9444-2de2db154149" />


### 10. Downloadable Engineering Report
Exportable Markdown report containing analysis results,
engineering feedback, and improved source code.

<img width="500"  alt="Screenshot 2026-12-23 203733" src="https://github.com/user-attachments/assets/7f239907-80b7-4688-bc64-54ba349a37ac" />


---

## System Architecture

```mermaid
flowchart TD
    U[Developer] --> F[React and Vite Frontend]
    F -->|HTTPS REST API and JWT| B[Spring Boot Backend]

    B --> S[Spring Security and JWT Filter]
    S --> C[Application Controllers]

    C --> A[Static Analysis Engine]
    C --> G[Gemini AI Service]
    C --> D[Docker Sandbox Runner]
    C --> H[GitHub Integration]
    C --> M[MongoDB Atlas]

    G --> GA[Google Gemini API]
    H --> GH[GitHub API]
    D --> R[Isolated Local Execution Containers]

    A --> E[Review and Scoring Workflow]
    G --> E
    D --> E

    E --> M
    E --> F
```

The frontend communicates with a stateless REST API.
The backend coordinates authentication, code analysis, AI
integration, repository access, scoring, and persistence.

The Docker execution engine is enabled locally and disabled
in the public cloud deployment.

---

## Code Review Workflow

```mermaid
flowchart LR
    A[Submit Source Code] --> B[Validate Input]
    B --> C[Verify User and Project Access]
    C --> D[Static Analysis]
    C --> E[AI Review]
    C --> F{Runtime Enabled?}
    F -->|Yes| G[Docker Execution]
    F -->|No| H[Not Executed]
    D --> I[Aggregate Review]
    E --> I
    G --> I
    H --> I
    I --> J[Persist Review]
    J --> K[Dashboard and Report]
```

1. The developer submits source code or selects a GitHub repository.
2. The backend validates input and verifies authenticated access.
3. Static analysis evaluates source code characteristics.
4. Gemini generates structured engineering feedback.
5. Runtime evaluation is performed when the local sandbox is enabled.
6. Results are aggregated and stored in MongoDB.
7. The frontend presents scores, feedback, and refactoring suggestions.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React, JavaScript, Vite, CSS |
| Backend | Java 21, Spring Boot 4.1.1 |
| API | REST, JSON, OpenAPI |
| Authentication | Spring Security, JWT, BCrypt |
| Database | MongoDB Atlas, Spring Data MongoDB |
| Artificial Intelligence | Google Gemini API |
| Static Analysis | Custom Java-based heuristic analysis engine |
| Runtime Execution | Docker |
| GitHub Integration | GitHub App, OAuth authorization, REST API |
| Encryption | AES-256-GCM |
| Testing | JUnit, Mockito, Spring Boot Test |
| Build Tools | Maven, npm |
| Version Control | Git, GitHub |
| Frontend Hosting | Vercel |
| Backend Hosting | Render |

---

## Security Architecture

Security controls are implemented across authentication,
authorization, external integrations, and local execution.

### Authentication and Authorization

- Stateless JWT-based authentication
- BCrypt password hashing
- Protected application endpoints
- User-scoped project and review access
- Restricted signup payload to prevent mass assignment
- Explicit CORS origin configuration
- Removal of unnecessary default Spring Boot authentication
- Input validation and request size restrictions

### GitHub Integration Security

- Read-only repository permissions
- OAuth state validation and expiration
- AES-256-GCM encryption of GitHub access tokens at rest
- Random initialization vectors for token encryption
- Authenticated encryption for ciphertext integrity
- Environment-based credential configuration

### Docker Execution Security

The local execution engine applies container restrictions including:

- Disabled container networking
- CPU and memory limits
- Process count restrictions
- Read-only root filesystem
- Non-root execution
- Dropped Linux capabilities
- No-new-privileges configuration
- Execution timeout enforcement
- Temporary execution directories

These controls reduce execution risks but do not constitute
a formally audited, production-grade multi-tenant sandbox.

### Secret Management

- Environment variables for sensitive credentials
- Environment files excluded from Git tracking
- Sensitive files excluded from Docker build context
- No hardcoded production credentials required
- Encryption keys managed outside source control

---

## Reliability and Error Handling

The application incorporates defensive engineering practices:

- Bounded retry handling for transient Gemini service failures
- Up to three total attempts for retryable requests
- HTTP error handling
- AI response validation and structured parsing
- Graceful handling of unavailable AI analysis
- Unsupported source file handling
- Runtime timeout handling
- Authentication and authorization error responses
- Explicit reporting when runtime execution is unavailable

The system distinguishes between static analysis, AI-generated
feedback, and actual runtime execution rather than reporting
unexecuted code as successfully executed.

---

## Automated Testing

The backend includes 40 automated tests covering application
startup, analysis logic, security, AI integration, Docker execution
behavior, and token encryption.

| Test Area | Test Count |
|---|---:|
| Static analysis | 16 |
| Docker sandbox runner | 8 |
| Gemini service | 8 |
| GitHub token encryption | 5 |
| Authentication and isolation security | 2 |
| Application context | 1 |
| **Total** | **40** |

Latest verified test result:

```text
Tests run: 40
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

Run the backend test suite:

```bash
cd ai-tech-lead
./mvnw clean test
```

For Windows:

```cmd
cd ai-tech-lead
mvnw.cmd clean test
```

The frontend production build can be verified using:

```bash
cd ai-tech-lead-frontend
npm install
npm run build
```

---

## Repository Structure

```text
ai-tech-lead-saas/
│
├── ai-tech-lead/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/techlead/ai_tech_lead/
│   │   │   │       ├── ast/
│   │   │   │       ├── config/
│   │   │   │       ├── controller/
│   │   │   │       ├── security/
│   │   │   │       └── service/
│   │   │   └── resources/
│   │   │       └── application.properties
│   │   └── test/
│   ├── Dockerfile
│   ├── Dockerfile.typescript
│   ├── .dockerignore
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── ai-tech-lead-frontend/
│   ├── src/
│   ├── public/
│   └── package.json
│
└── README.md
```

The repository is organized as a monorepo containing independently
deployable frontend and backend applications.

---

## Local Development Setup

### Prerequisites

- Java 21 or a compatible JDK
- Node.js compatible with the frontend dependencies
- npm
- Git
- Docker Desktop for local runtime execution
- MongoDB Atlas account or compatible MongoDB instance
- Google Gemini API credentials
- GitHub App credentials

### 1. Clone the Repository

```bash
git clone https://github.com/ghausiyaansari77-art/ai-tech-lead-saas.git
cd ai-tech-lead-saas
```

### 2. Configure Backend Environment Variables

Create a `.env` file inside the `ai-tech-lead` directory.

```env
PORT=8085

MONGO_URI=your_mongodb_connection_string

GEMINI_API_KEY=your_gemini_api_key
GEMINI_API_URL=your_gemini_api_endpoint

JWT_SECRET=your_secure_jwt_signing_secret
JWT_EXPIRATION_MS=86400000

GITHUB_CLIENT_ID=your_github_app_client_id
GITHUB_CLIENT_SECRET=your_github_app_client_secret
GITHUB_REDIRECT_URI=http://localhost:8085/api/github/callback

GITHUB_TOKEN_ENCRYPTION_KEY=your_base64_encoded_32_byte_key

FRONTEND_URL=http://localhost:5173

SANDBOX_ENABLED=false
```

Use cryptographically secure secrets. The GitHub token encryption
key must decode to exactly 32 bytes.

Keep the encryption key stable when accessing an existing database
containing encrypted GitHub tokens.

Never commit the `.env` file.

### 3. Configure GitHub App

Create a GitHub App with the following settings:

| Setting | Value |
|---|---|
| Homepage URL | http://localhost:5173 |
| Redirect URI | http://localhost:8085/api/github/callback |
| Repository contents | Read-only |
| Repository metadata | Read-only |

Install the GitHub App on repositories that should be accessible
to the application.

### 4. Start the Backend

Linux or macOS:

```bash
cd ai-tech-lead
./mvnw spring-boot:run
```

Windows:

```cmd
cd ai-tech-lead
mvnw.cmd spring-boot:run
```

Backend runs at:

```text
http://localhost:8085
```

### 5. Start the Frontend

Open another terminal from the repository root:

```bash
cd ai-tech-lead-frontend
npm install
```

Create a frontend `.env` file:

```env
VITE_API_BASE_URL=http://localhost:8085
```

Start the development server:

```bash
npm run dev
```

Frontend runs at:

```text
http://localhost:5173
```

### 6. Enable Optional Local Runtime Execution

Start Docker Desktop and verify Docker availability:

```bash
docker info
```

Ensure the required language runtime images and custom TypeScript
image are available to the Docker sandbox runner.

Update the backend environment configuration:

```env
SANDBOX_ENABLED=true
```

Restart the backend.

Only enable runtime execution in an appropriately isolated and
controlled environment.

---

## API Documentation

The backend exposes REST APIs for authentication, project management,
code review, GitHub integration, and review history.

The OpenAPI specification is available at:

[View OpenAPI JSON](https://ai-tech-lead-backend.onrender.com/api/docs/openapi.json)

### Authentication

Protected API requests use the following header:

```http
Authorization: Bearer <JWT_TOKEN>
```

### Selected Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | /api/auth/signup | Register a user |
| POST | /api/auth/login | Authenticate a user |
| GET | /api/github/callback | Handle GitHub authorization |
| GET | /api/docs/openapi.json | Retrieve API specification |

Refer to the OpenAPI specification and backend controllers for
additional endpoints and request schemas.

---

## Cloud Deployment Architecture

```mermaid
flowchart LR
    U[Developer Browser] --> V[Vercel Frontend]
    V -->|HTTPS and JWT| R[Render Backend]
    R --> M[MongoDB Atlas]
    R --> G[Google Gemini API]
    R --> H[GitHub API]
```

| Component | Hosting |
|---|---|
| React frontend | Vercel |
| Spring Boot backend | Render |
| Database | MongoDB Atlas |
| AI analysis | Google Gemini API |
| Repository integration | GitHub API |

### Live Application

https://ai-tech-lead-saas.vercel.app/

### Backend Service

https://ai-tech-lead-backend.onrender.com

### Deployment Modes

| Capability | Local Environment | Cloud Demo |
|---|---|---|
| Authentication | Available | Available |
| Static analysis | Available | Available |
| AI code review | Available | Available |
| GitHub integration | Available | Available |
| Review history | Available | Available |
| Report export | Available | Available |
| Docker runtime execution | Available when configured | Disabled |

The cloud deployment intentionally disables arbitrary code
execution using `SANDBOX_ENABLED=false`.

This preserves the static and AI-assisted review workflow
without exposing a privileged Docker daemon in the public
hosting environment.

The Render free instance may experience cold-start delays
after periods of inactivity.

---

## Engineering Decisions and Trade-offs

| Decision | Rationale |
|---|---|
| Stateless JWT authentication | Avoid server-side session dependency |
| Separate static and AI analysis | Distinguish deterministic heuristics from model-generated feedback |
| AES-GCM token encryption | Protect stored GitHub tokens and detect ciphertext tampering |
| Read-only GitHub permissions | Apply the principle of least privilege |
| Bounded AI retries | Handle transient failures without indefinite retry loops |
| Docker resource restrictions | Reduce risks during local code execution |
| Cloud execution feature flag | Avoid exposing arbitrary execution on unsuitable hosting infrastructure |
| Separate frontend and backend deployments | Allow independent builds and deployment lifecycles |
| MongoDB persistence | Store structured reviews and flexible AI-generated results |

---

## Known Limitations

- Static complexity analysis is heuristic rather than a complete
  compiler-grade or language-specific semantic analysis.
- AI-generated feedback can be inaccurate and requires developer
  validation.
- Code quality scores are estimates, not formal correctness proofs.
- Runtime execution is disabled in the public cloud demo.
- Repository reviews depend on supported file types and configured
  analysis limits.
- GitHub repository access depends on application installation
  and granted permissions.
- Source code submitted for AI analysis is processed by an external
  AI service. Users should only submit code they are authorized
  to share.
- Free-tier cloud hosting may introduce cold-start delays.
- Production-scale load testing and independent security audits
  have not been performed.

---

## Future Enhancements

- Dedicated, isolated remote code execution infrastructure
- Language-specific AST and semantic analysis
- Pull request-level automated reviews
- Asynchronous repository review jobs
- Distributed rate limiting and caching
- Advanced observability and performance monitoring
- Organization-level collaboration and role-based access control
- Automated CI/CD quality gates
- Load testing and performance benchmarking

---

## Project Outcomes

This project demonstrates the implementation of a complete
AI-assisted software engineering platform, including:

- Full-stack application development
- REST API design and integration
- Authentication and authorization
- Secure third-party credential management
- Generative AI integration
- Static code analysis
- Container-based execution
- Automated software testing
- Cloud deployment
- Security-aware architectural decision-making

---

## Author

**Ghausiya Ansari**

Software Engineering | Full-Stack Development | AI Integration

- GitHub: https://github.com/ghausiyaansari77-art
- Live Project: https://ai-tech-lead-saas.vercel.app/

---

<div align="center">

**AI Tech Lead — Engineering Intelligence for Better Code**

Built with Java, Spring Boot, React, MongoDB, Docker, and Generative AI.

If you find this project useful, consider giving the repository a star.

</div>
