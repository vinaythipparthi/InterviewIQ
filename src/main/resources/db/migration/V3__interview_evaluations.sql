ALTER TABLE evaluations
  ADD COLUMN interview_id BIGINT NULL,
  ADD COLUMN technical_score INT NULL,
  ADD COLUMN communication_score INT NULL,
  ADD COLUMN strengths LONGTEXT NULL,
  ADD COLUMN weaknesses LONGTEXT NULL,
  ADD COLUMN recommendations LONGTEXT NULL,
  ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  ADD INDEX idx_evaluation_interview (interview_id),
  ADD CONSTRAINT fk_evaluation_interview FOREIGN KEY (interview_id) REFERENCES interviews(id);
