# Database design

Flyway migrations create and evolve the schema. Hibernate validates it at startup. Ownership checks in services ensure users can access only their own resumes, interviews, and answers.

```mermaid
erDiagram
  USER ||--o{ RESUME : uploads
  USER ||--o{ INTERVIEW : owns
  RESUME o|--o{ INTERVIEW : informs
  INTERVIEW ||--o{ QUESTION : contains
  QUESTION ||--o{ ANSWER : receives
  USER ||--o{ ANSWER : submits
  ANSWER o|--o{ EVALUATION : receives
  INTERVIEW ||--o{ EVALUATION : summarizes
```

| Table | Main fields | Relationships |
|---|---|---|
| `users` | id, name, unique email, BCrypt password, role, created_at | Owns resumes, interviews, and answers |
| `resumes` | id, user_id, file_name, file_path, extracted_text, extracted_skills, uploaded_at | Belongs to a user |
| `interviews` | id, user_id, resume_id, role, technology, experience_level, difficulty, interview_type, status, duration, final_score, created_at, completed_at | Belongs to a user; may reference a resume |
| `questions` | id, interview_id, question_text, expected_concepts, difficulty_level, question_order | Belongs to an interview |
| `answers` | id, question_id, user_id, answer_text, submitted_at | Belongs to a question and user |
| `evaluations` | id, answer_id, interview_id, score, feedback, technical_score, communication_score, strengths, weaknesses, recommendations, created_at | May reference an answer or an interview summary |

The schema indexes account email and parent/owner IDs used by lookups. Evaluation metrics shown immediately after scoring include provider feedback; persisted interview summaries keep the scores and written strengths, weaknesses, and recommendations.
