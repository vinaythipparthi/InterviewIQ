ALTER TABLE evaluations ADD COLUMN interview_id BIGINT NULL;
ALTER TABLE evaluations ADD COLUMN technical_score INT NULL;
ALTER TABLE evaluations ADD COLUMN communication_score INT NULL;
ALTER TABLE evaluations ADD COLUMN strengths LONGTEXT NULL;
ALTER TABLE evaluations ADD COLUMN weaknesses LONGTEXT NULL;
ALTER TABLE evaluations ADD COLUMN recommendations LONGTEXT NULL;
ALTER TABLE evaluations ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);
ALTER TABLE evaluations ADD INDEX idx_evaluation_interview (interview_id);
ALTER TABLE evaluations ADD CONSTRAINT fk_evaluation_interview FOREIGN KEY (interview_id) REFERENCES interviews(id);
