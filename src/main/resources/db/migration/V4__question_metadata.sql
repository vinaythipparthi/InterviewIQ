ALTER TABLE questions
  ADD COLUMN expected_concepts VARCHAR(2000) NULL,
  ADD COLUMN difficulty_level VARCHAR(30) NULL,
  ADD COLUMN question_order INT NULL;
