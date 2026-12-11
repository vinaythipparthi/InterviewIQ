CREATE TABLE users (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255), email VARCHAR(254) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL, role VARCHAR(30) NOT NULL DEFAULT 'CANDIDATE',
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
);
CREATE TABLE interviews (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, role VARCHAR(255),
  experience_level VARCHAR(255), difficulty VARCHAR(255), duration INT,
  final_score INT, completed_at DATETIME(6)
);
CREATE TABLE questions (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, interview_id BIGINT NOT NULL,
  question_text VARCHAR(5000), INDEX idx_questions_interview (interview_id)
);
CREATE TABLE answers (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, question_id BIGINT NOT NULL,
  answer_text VARCHAR(5000), INDEX idx_answers_question (question_id)
);
CREATE TABLE evaluations (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, answer_id BIGINT NULL,
  score INT, feedback VARCHAR(500), INDEX idx_evaluations_answer (answer_id)
);
