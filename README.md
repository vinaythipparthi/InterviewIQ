# InterviewIQ

InterviewIQ is an AI-assisted mock interview application. Candidates choose a role and skill, answer generated interview questions, and review scores, strengths, and practice suggestions.

The Java backend serves the HTML, CSS, JavaScript, and REST APIs from one application. MySQL stores account and interview data. Google Gemini generates questions, analyzes resume text, evaluates answers, and produces written feedback through Spring AI.

## Features

- Account registration and sign-in with BCrypt passwords and JWT authentication.
- Profile editing and text-based PDF resume upload, up to 5 MB.
- Interview setup by role, technology, experience, difficulty, and duration.
- Resume-aware questions and browser speech playback with a replay control.
- Typed answers or browser speech recognition for dictation.
- Batch AI evaluation with scores from 0 to 100 and written feedback.
- Dashboard, interview history, and searchable recommendations.
- Protected APIs with ownership checks and Swagger documentation.

## Requirements

- Java 17 or a compatible newer JDK; the Maven project targets Java 17.
- Maven available on your PATH.
- MySQL 8 with a running local service.
- A Gemini API key with access to the configured model.
- A modern browser. Voice input and available playback voices depend on the browser and operating system.

Node.js and Python are optional tools for the verification scripts; they are not required to run the application.

## Local setup

Run these commands from the project root.

1. Create the MySQL database:

   ```sql
   CREATE DATABASE interviewiq;
   ```

2. Create your local configuration file:

   ```powershell
   Copy-Item .env.example .env
   ```

   If `.env` already exists, edit it instead of overwriting it. Supply your own values for:

   | Variable | Purpose |
   | --- | --- |
   | `DB_URL` | JDBC URL for the `interviewiq` database |
   | `DB_USERNAME` | MySQL account used by the application |
   | `DB_PASSWORD` | Password for that MySQL account |
   | `GEMINI_API_KEY` | Gemini Developer API credential |
   | `GEMINI_MODEL` | Model identifier; the example currently uses `gemini-3.8-flash` |
   | `GEMINI_FALLBACK_MODEL` | Model tried for Gemini HTTP 503 overload; defaults to `gemini-3.5-flash-lite` |
   | `JWT_SECRET` | Random signing secret containing at least 32 UTF-8 bytes |
   | `UPLOAD_DIRECTORY` | Writable location for uploaded PDFs; defaults to `./uploads` |

   Spring imports `.env` as a Java properties file. Do not use shell `export` statements or surround values with quotes. Real credentials belong in this ignored local file or environment variables, not in source control. The database user needs permission to apply Flyway schema migrations.

3. Start the application on Windows:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\run-local.ps1
   ```

   The execution-policy option applies to this process. The launcher locates your Maven cache and starts Spring Boot. With a correctly configured Java/Maven environment, `mvn spring-boot:run` also works.

4. Open [InterviewIQ](http://localhost:8038/) and create an account.

   API documentation: [Swagger UI](http://localhost:8038/swagger-ui.html).

The default port is `8038`; set `SERVER_PORT` to change it. Flyway applies migrations at startup and Hibernate validates the resulting schema. Do not replace schema validation with `ddl-auto=update`.

## Using the application

1. Sign in and optionally upload/select a resume in Profile.
2. Start an interview and choose your role, experience, skill, difficulty, and duration.
3. Read or listen to each question. Type an answer or use Start Speaking for dictation.
4. Submit your answers and review the evaluation.
5. Open Recommendations for saved feedback and suggestions for your next session.

If automatic question audio is blocked, click **Replay question**. Microphone access requires browser permission. Resume parsing requires a PDF containing selectable text; OCR for scanned PDFs is not implemented.

## Verification

Run the Java service tests:

```powershell
mvn test
```

With the application running, run the live API checks:

```powershell
python scripts/verify-local.py
python scripts/verify-local.py --resume-only
```

These scripts create separate synthetic accounts and make real Gemini requests. The interview check leaves a test interview in its test account; the resume check deletes its synthetic resume afterward. They may consume API quota and fail when Gemini is overloaded.

Browser checks use Playwright and an installed Chrome browser:

```powershell
npm.cmd install --prefix "$env:TEMP\interviewiq-browser" playwright
node scripts/verify-browser.cjs --fixtures
node scripts/verify-browser.cjs --fixtures --mobile
node scripts/verify-recommendations.cjs
node scripts/verify-responsive.cjs
```

The fixture checks simulate AI responses to verify the interface. To run the interview browser check with live AI instead, omit `--fixtures`. These browser scripts use Windows temporary-directory paths.

## Project layout

```text
src/main/java/com/interviewiq/
  ai/           Gemini prompts and response parsing
  config/       Spring, security, CORS, and AI configuration
  controller/   HTTP endpoints
  dto/          Request and response types
  entity/       Database entities
  exception/    Application exceptions and API error handling
  repository/   Database queries
  security/     JWT authentication
  service/      Interview and account workflows
  util/         PDF parsing and file storage
src/main/resources/
  db/migration/ Flyway SQL migrations
  static/       Browser pages, styles, and scripts
src/test/       Java tests
scripts/        Repeatable API and browser checks
docs/           Architecture and technical documentation
```

## AI behavior and limitations

Gemini is an external service; quotas, network failures, or provider overload can temporarily prevent generation. The UI supports retries. Valid resume uploads can still succeed without AI skill analysis, preserving the extracted text for question personalization.

When Gemini returns HTTP 503 overload, the shared AI service tries `GEMINI_FALLBACK_MODEL`. Credential, permission, model, and quota failures show specific safe messages instead of being mislabeled as temporary overload. A quota error still requires checking Google AI Studio usage/limits or waiting for the applicable limit to reset. To use the lighter model directly, set `GEMINI_MODEL=gemini-3.5-flash-lite` in Render; do not expect code changes to increase provider quotas.

Scores and confidence are AI estimates from answer text. They do not measure vocal confidence, emotion, facial expressions, or hiring suitability. Speech playback and dictation use browser capabilities; they are not Gemini audio features.

## More documentation

For TiDB Cloud, use `SPRING_PROFILES_ACTIVE=prod,tidb` with a fresh database so Flyway uses the TiDB-compatible migration directory. Recovery from an initial failed migration is described in the Render deployment guide.

- [Render deployment](docs/RENDER_DEPLOYMENT.md)

- [Technology stack, tools, and implemented AI concepts](docs/TECH_STACK_AND_AI.md)
- [API documentation](docs/api-documentation.md)
- [Database design](docs/database-design.md)
- [Project overview](docs/project-overview.md)
