# InterviewIQ

InterviewIQ is a Spring Boot application with a browser-based mock interview workflow. It uses MySQL for accounts and interview history, and Gemini through Spring AI for questions, resume analysis, answer scoring, and feedback.

## Features

- Register and sign in with BCrypt-hashed passwords and JWT access tokens.
- Edit a profile and upload/select a PDF resume for interview personalization.
- Choose an interview role, technology or skill, experience level, difficulty, and duration.
- Generate and save interview questions based on the selected setup and optional resume text.
- Capture typed or spoken answers, evaluate them with Gemini, and save scores and feedback.
- Review interview history, real saved strengths and weaknesses, and dashboard trends.
- Browse protected REST endpoints in Swagger UI.

## Architecture

The application is a layered monolith. Controllers handle HTTP requests and validation, services coordinate workflows, repositories access MySQL, and the `ai` package contains Gemini prompts and response checks. The `security` package validates JWTs. DTOs keep persistence entities out of API responses.

## Stack

Java 17, Spring Boot 3.3.5, Spring Security, Spring Data JPA, MySQL 8, Flyway, Spring AI Google GenAI, JJWT, PDFBox, springdoc OpenAPI, and Maven.

## Local setup

1. Install Java 17, Maven, and MySQL 8. Create the database:

   ```sql
   CREATE DATABASE interviewiq;
   ```

2. Copy `.env.example` to `.env`. Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `GEMINI_API_KEY`, `GEMINI_MODEL`, and a `JWT_SECRET` with at least 32 bytes. The database account must be allowed to create/alter tables because Flyway applies the migrations.
3. Start MySQL, then run `./run-local.ps1` in PowerShell. The app listens at `http://localhost:8038`.
4. Open `http://localhost:8038/` and sign up. Swagger UI is at `http://localhost:8038/swagger-ui.html`.

Flyway owns schema changes. Hibernate validates the schema at startup; do not use `ddl-auto=update` to change the schema.
