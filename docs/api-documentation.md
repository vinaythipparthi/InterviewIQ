# API documentation

All `/api/**` routes except `/api/auth/register` and `/api/auth/login` require `Authorization: Bearer <token>`. Errors use JSON with `timestamp`, `status`, and `error` fields. Swagger UI is available at `/swagger-ui.html`.

AI failures return HTTP 503 with a safe `error` description distinguishing credential/access problems, unavailable models, quota limits, provider overload, connection failures, and malformed output when that cause is available. Upstream messages, candidate text, and credentials are not returned. Render logs include the upstream status and the same safe description.

For provider HTTP 503 overload only, `AIService` tries the configured Gemini fallback model before returning an error. Default fallback: `gemini-3.5-flash-lite`, configurable with `GEMINI_FALLBACK_MODEL`. Authentication, permission, and quota failures do not trigger model fallback.

## Authentication and profile

| Method | Path | Request | Response |
|---|---|---|---|
| POST | `/api/auth/register` | `{ "name": "Asha", "email": "asha@example.com", "password": "long-password" }` | `{ "success": true, "token": "...", "tokenType": "Bearer", "message": "Registration successful" }` |
| POST | `/api/auth/login` | `{ "email": "asha@example.com", "password": "long-password" }` | Bearer token response |
| GET | `/api/users/me` | None | Public profile fields: id, name, email, role |
| PUT | `/api/users/me` | `{ "name": "Asha" }` | Updated public profile |

## Resumes

| Method | Path | Request | Response |
|---|---|---|---|
| POST | `/api/resumes/upload` | `multipart/form-data`, PDF field `file`, max 5 MB | Saved resume metadata and extracted analysis |
| GET | `/api/resumes` | None | Resumes belonging to the caller |
| GET | `/api/resumes/{id}` | None | One owned resume |
| DELETE | `/api/resumes/{id}` | None | `204 No Content` |

## Interviews, questions, and answers

| Method | Path | Request | Response |
|---|---|---|---|
| POST | `/api/interviews` | `{ "jobRole": "Java Developer", "technology": "Spring Boot", "difficulty": "MEDIUM", "interviewType": "TECHNICAL", "experienceLevel": "Fresher", "duration": 20, "resumeId": null }` | Created interview, HTTP 201 |
| GET | `/api/interviews` | None | Caller-owned interview list |
| GET | `/api/interviews/{id}` | None | One owned interview |
| POST | `/api/interviews/{id}/start` | None | Interview with `IN_PROGRESS` status |
| POST | `/api/interviews/{id}/complete` | None | Completed interview |
| GET | `/api/interviews/{id}/questions` | None | Saved question list |
| POST | `/api/interviews/{id}/generate-questions` | None | Generates questions once and returns saved questions |
| POST | `/api/questions/{id}/answers` | `{ "answerText": "My answer" }` | Saved answer, HTTP 201; interview must be in progress |

## Evaluation and feedback

| Method | Path | Request | Response |
|---|---|---|---|
| POST | `/api/interviews/{id}/evaluate` | None; answers must already be saved | Overall score, confidence, filler-word count, relevance, and written feedback |
| GET | `/api/interviews/{id}/evaluation` | None | Latest persisted interview summary |
| GET | `/api/interviews/{id}/feedback` | None | Additional Gemini feedback JSON |
| GET | `/api/dashboard` | None | Scores, recent interviews, and saved feedback metrics |

Example login:

```bash
curl -X POST http://localhost:8038/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"long-password"}'
```

Copy the returned token into an `Authorization: Bearer <token>` header for protected routes. Never place real API keys, JWT secrets, or database passwords in requests saved to source control.

Evaluation metrics (`fillerWords` and `relevance`) are persisted with new summaries and returned when reopening them. Older summaries use 0 and medium as defaults. Completing an already evaluated interview without a score preserves its saved score. Question counts follow duration: 3 below 20 minutes, 5 below 30 minutes, and 7 for longer interviews. A resume upload can succeed with empty analysis (`{}`) when Gemini is unavailable; its extracted PDF text remains usable.
