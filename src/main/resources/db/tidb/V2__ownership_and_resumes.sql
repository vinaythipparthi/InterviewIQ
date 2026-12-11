ALTER TABLE interviews ADD COLUMN user_id BIGINT NULL;
ALTER TABLE interviews ADD COLUMN technology VARCHAR(255);
ALTER TABLE interviews ADD COLUMN resume_id BIGINT NULL;
ALTER TABLE interviews ADD COLUMN interview_type VARCHAR(40) NOT NULL DEFAULT 'MIXED';
ALTER TABLE interviews ADD COLUMN status VARCHAR(40) NOT NULL DEFAULT 'CREATED';
ALTER TABLE interviews ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);
ALTER TABLE interviews ADD INDEX idx_interviews_owner (user_id);
ALTER TABLE interviews ADD INDEX idx_interviews_resume (resume_id);
ALTER TABLE interviews ADD CONSTRAINT fk_interviews_user FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE answers ADD COLUMN user_id BIGINT NULL;
ALTER TABLE answers ADD COLUMN submitted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);
ALTER TABLE answers ADD INDEX idx_answers_owner (user_id);
ALTER TABLE answers ADD CONSTRAINT fk_answers_user FOREIGN KEY (user_id) REFERENCES users(id);
CREATE TABLE resumes (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  file_name VARCHAR(255) NOT NULL,
  file_path VARCHAR(1024) NOT NULL,
  extracted_text LONGTEXT,
  extracted_skills LONGTEXT,
  uploaded_at DATETIME(6) NOT NULL,
  INDEX idx_resume_user (user_id),
  CONSTRAINT fk_resumes_user FOREIGN KEY (user_id) REFERENCES users(id)
);
ALTER TABLE interviews ADD CONSTRAINT fk_interviews_resume FOREIGN KEY (resume_id) REFERENCES resumes(id);
