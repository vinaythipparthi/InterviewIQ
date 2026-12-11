# InterviewIQ: Technology Stack, Tools, and AI Implementation

This document describes what the repository currently implements. Versions below are declared in `pom.xml`; dependencies without explicit versions are managed by the Spring Boot or Spring AI dependency management configuration.

## 1. Technology stack

| Area | Technology | Role in InterviewIQ |
| --- | --- | --- |
| Language | Java 17 target | Backend application and business logic |
| Application framework | Spring Boot 3.3.5 | Configuration, dependency injection, application startup, embedded web server |
| Web layer | Spring Web / Spring MVC | REST endpoints, request handling, and static file serving |
| Authentication and authorization | Spring Security | JWT authentication, candidate access, and protected API routes |
| Password hashing | BCrypt | Hashes account passwords and verifies sign-in attempts |
| Access tokens | JJWT 0.12.6 | Issues and verifies signed JWTs |
| Persistence | Spring Data JPA / Hibernate | Maps entities to database records and executes repository queries |
| Database | MySQL 8 / MySQL Connector/J | Stores users, resumes, interviews, questions, answers, and evaluations |
| Database migrations | Flyway Core and Flyway MySQL | Versioned schema creation and changes |
| Request validation | Jakarta Bean Validation | Checks required fields, lengths, enum values, and numeric ranges |
| AI integration | Spring AI 1.1.0 Google GenAI starter | Connects Spring's ChatClient to Gemini |
| JSON processing | Jackson ObjectMapper / JsonNode | Serializes prompts and parses AI/API responses |
| PDF processing | Apache PDFBox 3.0.3 | Extracts text from uploaded PDFs |
| Boilerplate generation | Lombok 1.18.42 | Generates entity/DTO getters, setters, and constructors |
| API documentation | springdoc OpenAPI 2.6.0 | Swagger UI and generated API definitions |
| Frontend | HTML5, CSS3, plain JavaScript | Pages, responsive layouts, forms, navigation, and feedback cards |
| Browser networking | Fetch API | Calls the backend with bearer authorization |
| Browser state | localStorage | Stores the login token, wizard selections, and temporary answers/results |
| Speech output | Web Speech API speechSynthesis | Reads questions aloud using installed browser/system voices |
| Speech input | SpeechRecognition / webkitSpeechRecognition | Transcribes candidate speech into the answer field where supported |

The frontend has no React, Angular, or Vue runtime. The application is a layered monolith: browser → controller → service → repository/database, with AI helpers calling Gemini through the shared AI service.

## 2. Tools and their purposes

| Tool | Purpose | Needed to run the app? |
| --- | --- | --- |
| JDK | Compiles and runs Java | Yes |
| Maven | Resolves dependencies, builds the application, runs Java tests, starts Spring Boot | Yes for the documented development workflow |
| MySQL Server | Database service | Yes |
| PowerShell / `run-local.ps1` | Windows launcher with Maven cache configuration | Launcher is optional |
| Git | Version control | No |
| Swagger UI | Interactive API documentation | Included in the app |
| JUnit Jupiter | Java test framework through Spring Boot Test | Test dependency |
| Mockito | Repository mocks in service tests | Test dependency |
| Spring Security Test | Security test support | Test dependency |
| Python | Repeatable live API checks in `scripts/verify-local.py` | Verification only |
| Node.js / npm | JavaScript checks and browser verification tooling | Verification only |
| Playwright + Chrome | Browser interaction, layout, and error-state checks | Verification only |

Playwright is installed separately for the verification scripts; it is not a runtime dependency of the Java application. An IDE such as VS Code is useful for editing but is not required to start the app. Postman is not required by the runtime or the saved verification scripts.

## 3. Which AI is used?

### Google Gemini for text generation and analysis

All backend AI features use the configured Gemini model through the Gemini Developer API. They share one ChatClient and API configuration; the project does not use a separate trained model for each feature.

```properties
spring.ai.google.genai.api-key=${GEMINI_API_KEY:}
spring.ai.google.genai.chat.options.model=${GEMINI_MODEL:gemini-3.8-flash}
spring.ai.google.genai.chat.options.response-mime-type=application/json
```

`gemini-3.8-flash` is the current configured default, not a hard requirement of the application. `GEMINI_MODEL` can override it. Actual model availability and quota depend on the API account and provider.

| AI feature | Input | Output | Main implementation |
| --- | --- | --- | --- |
| Question generation | Role, experience, interview type, technology, difficulty, duration-based count, optional resume text | Questions and expected concepts | `QuestionService`, `AiQuestionGenerator` |
| Resume analysis | Text extracted from a PDF | Skills, technologies, education, experience | `ResumeService`, `AiResumeAnalyzer` |
| Answer evaluation | Questions, expected concepts, candidate answers | Per-answer scores, confidence estimates, relevance, filler counts, written feedback | `AiAnswerEvaluator`, `AIService.evaluateAnswers` |
| Additional feedback | Saved score, strengths, weaknesses, recommendations | Further feedback and learning areas | `EvaluationController`, `AiFeedbackGenerator` |

The normal interview flow sends all submitted answers together in one AI request. The shared service also contains a single-answer evaluation method. Recommendations displays feedback already saved during evaluation; opening that page does not generate a fresh Gemini response. Additional feedback is available through the separate `/feedback` API.

### Browser speech services

Question audio uses `SpeechSynthesisUtterance` and `speechSynthesis`. Voice selection prefers recognizable English female voices and natural/online voices when present. The result depends on the operating system and browser; no dedicated cloud TTS model is integrated.

Candidate dictation uses the browser's speech recognition API. The backend receives text, not an audio recording. The speech recognition engine is supplied by the browser and is separate from Gemini.

## 4. Implemented AI concepts

| Concept | How it is implemented | Important boundary |
| --- | --- | --- |
| Generative AI | Gemini creates interview questions, feedback, and practice suggestions | Output is generated and may vary between requests |
| Prompt engineering | Feature-specific instructions describe the task, expected fields, scoring ranges, and candidate context | Prompts are authored in Java; there is no prompt optimization/training pipeline |
| System and user message separation | A shared system message requests JSON; user messages carry feature instructions and input | This is a basic instruction structure, not a complete prompt-injection defense |
| Context-based personalization | Selected setup and resume text are placed directly in the question prompt | No embedding or semantic retrieval step is used |
| NLP information extraction | Gemini converts resume text into structured skill/background fields | PDFBox extracts PDF text; PDFBox itself is not the AI analyzer |
| LLM-based assessment | Gemini judges answer content against the question and expected concepts | Assessment is heuristic and should be treated as practice feedback |
| Structured JSON output | JSON MIME setting, requested output shapes, Jackson parsing | No formal provider response schema is currently supplied |
| Output validation | Checks score range, batch count/index uniqueness, required resume skills array, and question fields | Some optional fields use defaults; validation is not equally strict for every field |
| Batch inference | Multiple answers are serialized and evaluated in one model call | Reduces repeated request overhead; larger interviews still mean larger prompts |
| Context-size management | Resume analysis uses up to 20,000 characters; question prompts use up to 8,000 resume characters | Character caps are not tokenizer-based token budgeting |
| Result reuse | Generated questions and evaluation summaries are saved in MySQL | Database reuse is not provider prompt caching or conversational memory |
| Failure handling | AI exceptions become readable API errors; retries use bounded attempts/backoff; the UI offers retry paths | Provider overload can still prevent completion; browser timeout does not guarantee cancellation of backend work |
| Graceful degradation | Valid resume uploads can retain text with empty analysis when Gemini fails | This fallback does not invent skills or simulate successful AI analysis |

## 5. Evaluation and scoring

1. Saved candidate answers are joined to their interview questions and expected concepts.
2. The evaluator submits the pairs as one batch and requests a result for each index.
3. AI output is parsed, scores are checked, and results are matched back to their inputs.
4. The service averages answer scores and confidence estimates, totals filler counts, and chooses the most common relevance label.
5. Strengths, weaknesses, and recommendations are combined and stored with the interview summary. Filler-word and relevance values are also persisted for reopened reports.

Scores use a **0–100 scale**. The current summary's technical score equals the aggregate answer score, and communication score uses the aggregate text-based confidence estimate. They are not independently measured technical and audio metrics. The model can return `technicalAccuracy` text for each answer; that label is not a separately persisted summary score.

“Confidence” is inferred from answer wording. The application does not analyze pitch, pauses, accent, emotion, body language, or facial expressions. Filler-word counts are inferred from the supplied text, including any transcript produced by browser dictation.

## 6. Concepts not implemented

The project does not currently implement:

- Model training, fine-tuning, or a custom neural network.
- Embeddings, a vector database, semantic search, or a RAG pipeline.
- Autonomous agents, model tool calling, or multi-agent orchestration.
- Persistent multi-turn LLM conversation memory.
- Camera analysis, emotion detection, or audio-based confidence scoring.
- Gemini Live audio, dedicated neural TTS integration, or voice cloning.
- OCR for scanned or image-only resumes.
- Streaming model output or failover to a different AI provider.

For Gemini HTTP 503 overload errors, the shared AI service now tries the configured fallback model (`GEMINI_FALLBACK_MODEL`, default `gemini-3.5-flash-lite`). This is a real Gemini generation request. It does not apply to credential, permission, or quota errors. An empty fallback setting disables this behavior.

## 7. Where to read the implementation

| Location | What it contains |
| --- | --- |
| `src/main/java/com/interviewiq/service/AIService.java` | Shared JSON calls, batch evaluation, parsing and score validation |
| `src/main/java/com/interviewiq/ai/` | Question, resume, answer, and feedback helpers |
| `src/main/java/com/interviewiq/service/QuestionService.java` | Interview personalization and question persistence |
| `src/main/java/com/interviewiq/service/ResumeService.java` | PDF validation, text limits, and analysis fallback |
| `src/main/java/com/interviewiq/service/EvaluationService.java` | Score aggregation and summary persistence |
| `src/main/resources/static/live-interview.html` | Browser speech synthesis, recognition, timer, and answer entry |
| `src/main/resources/static/api.js` | Submission requests, browser timeouts, and saved-report recovery |
| `src/main/resources/application.properties` | AI, database, upload, and authentication settings |
| `pom.xml` | Backend dependencies and declared versions |

For setup and usage, see the separate [README](../README.md). For endpoints and persistence, see [API documentation](api-documentation.md) and [database design](database-design.md).

## 8. How the whole project works

InterviewIQ runs as **one Spring Boot application**. Its embedded Tomcat server serves both the website and REST endpoints, normally on port 8038. There is no separate frontend development server. MySQL and the external Gemini API are separate services.

### Startup

1. `InterviewIqApplication.main()` starts Spring Boot and scans the `com.interviewiq` packages.
2. Spring loads `application.properties`, the optional local `.env` properties file, environment overrides, and any active profile configuration.
3. The datasource connects to MySQL. Flyway applies unapplied SQL migrations; Hibernate validates the resulting tables.
4. Spring creates repositories, services, controllers, the security filter chain, and the configured AI ChatClient through dependency injection.
5. Tomcat listens for HTTP requests. `/` serves `index.html`, which opens `landing.html`.

An annotation such as `@Service` or `@RestController` tells Spring to create that class. A constructor declares the dependencies it needs; Spring supplies them. A service therefore receives a repository or AI helper without manually constructing it for each request.

### Website journey

```text
index → landing → signup → login → dashboard
                                    |
                                    +→ setup-role → experience + skill → difficulty → duration
                                    |                                               |
                                    |                                         create + start
                                    |                                               |
                                    |                                        live-interview
                                    |                                               |
                                    |                                           submitting
                                    |                                               |
                                    |                                             result
                                    |
                                    +→ my-interviews     saved interview history
                                    +→ recommendations   saved strengths and practice advice
                                    +→ profile           name editing + PDF resumes
                                    +→ settings          current account + sign-out
```

`localStorage` holds temporary browser state and the bearer token. MySQL is the durable source for accounts, interviews, answers, resumes, and evaluations. Clearing localStorage does not delete the database records, although temporary unsent answers/results can be lost.

## 9. Complete connection image

The diagram shows the actual implementation, including repository access from controllers and browser-provided speech features.

![Full InterviewIQ component and connection architecture](images/interviewiq-connections.svg)

Open the [full-size SVG](images/interviewiq-connections.svg) to zoom without losing detail, or use the [PNG image](images/interviewiq-connections.png) in a presentation. The reproducible drawing source is [`scripts/draw-architecture.py`](../scripts/draw-architecture.py).

### Layer diagram in Mermaid

This version is editable in Markdown renderers that support Mermaid. The SVG above works without Mermaid support.

```mermaid
flowchart TB
    Browser[HTML pages + JavaScript + CSS]
    Speech[Browser speech synthesis + recognition]
    Local[localStorage: session and temporary state]
    Security[SecurityConfig + JWT filter]
    JWT[JwtService + CustomUserDetailsService]
    Controllers[Auth / User / Interview / Question / Answer / Evaluation / Resume / Dashboard controllers]
    DTO[Request validation + response DTOs]
    Services[Auth / Interview / Question / Answer / Evaluation / Resume / Dashboard services]
    Helpers[AI question / answer / resume / feedback helpers]
    SharedAI[AIService → Spring AI ChatClient → Google GenAI]
    Gemini[External Gemini API]
    Repositories[Spring Data JPA repositories]
    ORM[Hibernate + MySQL Connector]
    DB[(MySQL)]
    Parser[ResumeParserUtil + PDFBox]
    Storage[FileStorageUtil]
    Disk[(Uploaded PDF files on disk)]
    Errors[GlobalExceptionHandler → HTTP error JSON]
    Migrations[Flyway SQL migrations]

    Browser <--> Speech
    Browser <--> Local
    Browser -->|Fetch: JSON or multipart PDF| Security
    Security --> JWT
    JWT -->|load account| Repositories
    Security -->|public routes or authenticated candidate| Controllers
    Controllers <--> DTO
    Controllers --> Services
    Controllers -->|profile and evaluation queries| Repositories
    Controllers -->|additional feedback endpoint| Helpers
    Services --> Repositories
    Services --> Helpers
    Helpers --> SharedAI --> Gemini
    Services -->|resume extraction| Parser
    Services -->|save or delete PDF| Storage --> Disk
    Repositories --> ORM --> DB
    Migrations --> DB
    Controllers -.->|exceptions| Errors
    Errors -.-> Browser
```

## 10. Every layer and its connections

| Layer | Input | Calls / dependencies | Output |
| --- | --- | --- | --- |
| Browser pages and scripts | User actions, selections, typed text or dictated transcript | Fetch API, localStorage, browser speech APIs | Authenticated HTTP requests and rendered screens |
| Security filter chain | HTTP request, optional bearer token | `JwtService`, `CustomUserDetailsService`, `UserRepository` | Authenticated principal or 401/403 response |
| Controllers | Route, authenticated email, validated input | Services; profile/evaluation controllers also use repositories | Response DTO or JSON |
| Services | Account identity and workflow data | Repositories, AI helpers, PDF/file utilities | Owned records, generated questions, aggregated results |
| AI helpers | Task context and candidate text | Shared `AIService` | Parsed question drafts, analysis, scores, or feedback |
| Shared AI service | System/user prompts | Spring AI ChatClient and Google GenAI SDK | Validated JSON-derived Java values or `AiProviderException` |
| Repositories | Entity operations and query parameters | JPA/Hibernate and JDBC driver | Persisted entities or query results |
| Entities | Java objects mapped with JPA annotations | MySQL tables and mapped relationships | Stored account/interview data |
| DTOs and records | Validated request data or selected entity fields | Controller mapping code | API shapes without password hashes or complete entity graphs |
| Utilities | PDF bytes, uploaded file, stored path | PDFBox and Java filesystem APIs | Extracted text or managed PDF file |
| Exception handling | Controller/service exceptions | `GlobalExceptionHandler` | Safe status/error/timestamp JSON; security errors have their own response handlers |
| Configuration | Properties, environment, constructor wiring | Spring Boot, security, CORS, AI, OpenAPI, Flyway | Initialized components and startup schema |

Dependencies usually flow downward. Repositories do not call controllers, and the database does not generate interview questions. Results return to the original caller through the Java call stack and HTTP response. Most endpoints use `Controller → Service → Repository`, but this project is not a strict enforcement of that pattern: `UserController` performs profile queries directly, and `EvaluationController` joins answers/questions before delegating scoring.

### Controller-to-implementation map

| Entry point | Main connections |
| --- | --- |
| `AuthController` | `AuthService → UserRepository`, password encoder, `JwtService` |
| `UserController` | `UserRepository` for the authenticated profile |
| `InterviewController` | `InterviewService → InterviewRepository + UserRepository + ResumeRepository` |
| `QuestionController` | `QuestionService → InterviewRepository + UserRepository + ResumeRepository + QuestionRepository + AiQuestionGenerator` |
| `AnswerController` | `AnswerService → UserRepository + QuestionRepository + InterviewRepository + AnswerRepository` |
| `EvaluationController` | `InterviewService`, user/question/answer/evaluation repositories, `EvaluationService`, `AiFeedbackGenerator` |
| `ResumeController` | `ResumeService → ResumeRepository + UserRepository + ResumeParserUtil + FileStorageUtil + AiResumeAnalyzer` |
| `DashboardController` | `DashboardService → UserRepository + InterviewRepository + EvaluationRepository` |

All four AI helpers use the same `AIService`, which uses the ChatClient created by `AiConfig`. `AiAnswerEvaluator` adapts answer inputs; `EvaluationService` aggregates the returned results and saves records.

## 11. Important workflows, step by step

### Registration and authenticated requests

```text
signup.html → AuthController.register → AuthService.register
  → normalize email → check UserRepository → BCrypt hash → save User → issue JWT

login.html → AuthController.login → AuthService.login
  → load User → BCrypt password comparison → JwtService.generate → browser stores token

next API request → Authorization: Bearer ... → JwtAuthenticationFilter
  → JwtService.subject verifies signature/expiry → load UserDetails and role
  → Spring Security authorizes → controller receives Authentication
```

The controller/service uses `Authentication.getName()` as the account email for ownership checks. Client-provided user IDs are not trusted to establish ownership.

### Resume upload and personalization

```text
profile.js → multipart PDF → ResumeController → ResumeService
  → validate size, filename and PDF signature
  → ResumeParserUtil / PDFBox extracts text
  → load owner → FileStorageUtil saves PDF to upload directory
  → AiResumeAnalyzer → AIService → Gemini extracts skills/background
  → ResumeRepository stores owner, path, extracted text and skills JSON
  → browser selects resumeId for the next interview
```

Gemini analysis failure is caught and represented by empty analysis; the valid resume text can still be stored. When creating an interview, the service verifies that the selected resume belongs to the candidate. Question generation reads the stored text into the prompt. Skills JSON is stored for the resume, while question personalization currently uses the extracted text itself.

### Question generation and answering

```text
duration.html → POST create interview → POST start → live-interview.html
  → api.js generateInterview → QuestionController → QuestionService
  → verify owner → reuse questions if present
  → otherwise load optional resume context and interview setup
  → AiQuestionGenerator → AIService → Gemini → parse question drafts
  → QuestionRepository saves ordered questions → browser displays them

typing / speech recognition → answer text → temporary answers array
  → submit all → submitting.html → api.js submits each answer
  → AnswerController → AnswerService validates ownership and IN_PROGRESS status
  → AnswerRepository creates or updates the candidate's answer
```

Question playback uses browser speech synthesis. It does not call Gemini for audio. The page offers retry when questions cannot be loaded, and answer controls stay disabled until loading succeeds.

### Evaluation and saved results

```text
submitting.html → api.js → POST /api/interviews/{id}/evaluate
  → EvaluationController verifies owner and loads saved questions/answers
  → builds QA pairs → EvaluationService → AiAnswerEvaluator
  → AIService.evaluateAnswers → one Gemini request for the batch
  → validate count, indices and scores → aggregate per-answer metrics
  → EvaluationRepository saves answer evaluations and interview summary
  → InterviewService.finish saves score + COMPLETED state
  → JSON response → localStorage result → result.html
```

If a submission request times out after the server has finished, a later browser retry checks the interview status and loads the saved evaluation instead of attempting to resave answers to a completed interview. This is recovery behavior, not a distributed job queue; concurrent requests can still require stronger coordination in a future production design.

### History, recommendations, and dashboard

- **History:** `my-interviews.js → InterviewController → InterviewService → InterviewRepository`.
- **Recommendations:** `recommendations.js` loads completed interviews and their persisted `/evaluation` summaries. Search filters the loaded reports in the browser; cards show strengths, weaknesses, and recommended practice.
- **Dashboard:** `dashboard.js → DashboardController → DashboardService` loads scored interviews and saved evaluation feedback to build statistics and trends.
- **Additional feedback:** only `/feedback` triggers `AiFeedbackGenerator` to request a further Gemini response. Loading Recommendations does not call it.

## 12. Database and file connections

```text
User ───< Resume
  |
  └─────< Interview ───< Question ───< Answer ───< Evaluation (answer-level)
             |                          |
             |                          └── owned by User
             ├── optional Resume
             └────────< Evaluation (interview summary)

Resume.filePath ───────────────> PDF stored in UPLOAD_DIRECTORY
Resume.extractedText ──────────> question-generation context
Resume.extractedSkills ────────> serialized Gemini analysis
```

`<` means multiple child records. An evaluation can reference an answer or an interview summary. The summary is selected using its interview ID with a null answer ID. The image/PDF files themselves are not stored as database blobs: the database stores their path and extracted content. The upload folder must therefore be kept alongside database backups if uploaded PDFs need to be retained.

## 13. Project tree and file responsibilities

The tree below lists source and support files. Generated `target/`, installed tools, `.git/`, local `.env` secrets, and uploaded PDFs are intentionally not expanded.

```text
interviewAi/
|-- src/
|   |-- main/
|   |   |-- java/
|   |   |   `-- com/
|   |   |       `-- interviewiq/
|   |   |           |-- ai/
|   |   |           |   |-- AiAnswerEvaluator.java
|   |   |           |   |-- AiFeedbackGenerator.java
|   |   |           |   |-- AiQuestionGenerator.java
|   |   |           |   `-- AiResumeAnalyzer.java
|   |   |           |-- config/
|   |   |           |   |-- AiConfig.java
|   |   |           |   |-- CorsConfig.java
|   |   |           |   |-- OpenApiConfig.java
|   |   |           |   `-- SecurityConfig.java
|   |   |           |-- controller/
|   |   |           |   |-- AnswerController.java
|   |   |           |   |-- AuthController.java
|   |   |           |   |-- DashboardController.java
|   |   |           |   |-- EvaluationController.java
|   |   |           |   |-- InterviewController.java
|   |   |           |   |-- QuestionController.java
|   |   |           |   |-- ResumeController.java
|   |   |           |   `-- UserController.java
|   |   |           |-- dto/
|   |   |           |   |-- AuthDtos.java
|   |   |           |   |-- AuthResponse.java
|   |   |           |   `-- DashboardResponse.java
|   |   |           |-- entity/
|   |   |           |   |-- Answer.java
|   |   |           |   |-- Evaluation.java
|   |   |           |   |-- Interview.java
|   |   |           |   |-- Question.java
|   |   |           |   |-- Resume.java
|   |   |           |   `-- User.java
|   |   |           |-- enums/
|   |   |           |   |-- DifficultyLevel.java
|   |   |           |   |-- InterviewStatus.java
|   |   |           |   |-- InterviewType.java
|   |   |           |   `-- UserRole.java
|   |   |           |-- exception/
|   |   |           |   |-- AiProviderException.java
|   |   |           |   |-- BadRequestException.java
|   |   |           |   |-- GlobalExceptionHandler.java
|   |   |           |   `-- ResourceNotFoundException.java
|   |   |           |-- repository/
|   |   |           |   |-- AnswerRepository.java
|   |   |           |   |-- EvaluationRepository.java
|   |   |           |   |-- InterviewRepository.java
|   |   |           |   |-- QuestionRepository.java
|   |   |           |   |-- ResumeRepository.java
|   |   |           |   `-- UserRepository.java
|   |   |           |-- security/
|   |   |           |   |-- CustomUserDetailsService.java
|   |   |           |   |-- JwtAuthenticationFilter.java
|   |   |           |   `-- JwtService.java
|   |   |           |-- service/
|   |   |           |   |-- AIService.java
|   |   |           |   |-- AnswerService.java
|   |   |           |   |-- AuthService.java
|   |   |           |   |-- DashboardService.java
|   |   |           |   |-- EvaluationService.java
|   |   |           |   |-- InterviewService.java
|   |   |           |   |-- QuestionService.java
|   |   |           |   `-- ResumeService.java
|   |   |           |-- util/
|   |   |           |   |-- FileStorageUtil.java
|   |   |           |   `-- ResumeParserUtil.java
|   |   |           `-- InterviewIqApplication.java
|   |   `-- resources/
|   |       |-- db/
|   |       |   `-- migration/
|   |       |       |-- V1__initial_schema.sql
|   |       |       |-- V2__ownership_and_resumes.sql
|   |       |       |-- V3__interview_evaluations.sql
|   |       |       |-- V4__question_metadata.sql
|   |       |       `-- V5__persist_evaluation_metrics.sql
|   |       |-- static/
|   |       |   |-- account-pages.css
|   |       |   |-- api.js
|   |       |   |-- dashboard.css
|   |       |   |-- dashboard.html
|   |       |   |-- dashboard.js
|   |       |   |-- difficulty.html
|   |       |   |-- duration.html
|   |       |   |-- experience.html
|   |       |   |-- index.html
|   |       |   |-- landing.html
|   |       |   |-- live-interview.html
|   |       |   |-- login.html
|   |       |   |-- my-interviews.html
|   |       |   |-- my-interviews.js
|   |       |   |-- profile.html
|   |       |   |-- profile.js
|   |       |   |-- recommendations.css
|   |       |   |-- recommendations.html
|   |       |   |-- recommendations.js
|   |       |   |-- result.html
|   |       |   |-- settings.html
|   |       |   |-- settings.js
|   |       |   |-- setup-role.html
|   |       |   |-- signup.html
|   |       |   |-- style.css
|   |       |   `-- submitting.html
|   |       |-- application-dev.properties
|   |       |-- application-prod.properties
|   |       `-- application.properties
|   `-- test/
|       `-- java/
|           `-- com/
|               `-- interviewiq/
|                   |-- interviewstarter/
|                   `-- service/
|                       |-- AnswerServiceTest.java
|                       |-- AuthServiceTest.java
|                       |-- DashboardServiceTest.java
|                       |-- EvaluationServiceTest.java
|                       |-- InterviewServiceTest.java
|                       `-- ResumeServiceTest.java
|-- scripts/
|   |-- draw-architecture.py
|   |-- verify-browser.cjs
|   |-- verify-local.py
|   `-- verify-recommendations.cjs
|-- docs/
|   |-- images/
|   |   |-- architecture.jpeg
|   |   |-- database.jpeg
|   |   |-- flow.jpeg
|   |   |-- interviewiq-connections.png
|   |   |-- interviewiq-connections.svg
|   |   `-- layers.jpeg
|   |-- api-documentation.md
|   |-- apis.pdf
|   |-- database-design.md
|   |-- project-overview.md
|   `-- TECH_STACK_AND_AI.md
|-- pom.xml                     # dependencies and build
|-- README.md                   # setup and usage
|-- .env.example                # credential placeholders
`-- run-local.ps1               # Windows launcher
```

### Reading order for a new programmer

1. Read `README.md`, `pom.xml`, and `application.properties` to understand startup and dependencies.
2. Open `InterviewIqApplication`, then `SecurityConfig` and `JwtAuthenticationFilter` to understand how requests enter the app.
3. Trace `InterviewController → InterviewService → InterviewRepository → Interview` for a simple complete path.
4. Trace `QuestionController → QuestionService → AiQuestionGenerator → AIService` for AI generation.
5. Read `EvaluationController` and `EvaluationService` for answer joins, batch evaluation, and persistence.
6. Read `ResumeService`, `ResumeParserUtil`, and `FileStorageUtil` for PDF handling.
7. Follow browser scripts from the corresponding HTML page; `api.js` is shared by live interview/submission pages.
8. Run the Java tests and use the scripts documented in README for live API and browser checks.

### Readability conventions

- Classes and methods are expanded across lines with consistent indentation and import ordering.
- Method comments describe their responsibility and important dependencies; generated Lombok accessors need no repeated comments.
- Small helpers name repeated operations such as account lookup, email normalization, JSON mapping, and feedback rendering.
- Browser HTML, CSS, and JavaScript use consistent formatting so nested structures and event handlers are visible.
- Tests document the behavior being protected. The architecture describes current code rather than implying a separate frontend server, vector database, or AI agent framework.
