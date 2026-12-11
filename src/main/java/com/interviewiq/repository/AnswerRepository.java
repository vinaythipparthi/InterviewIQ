package com.interviewiq.repository;

import com.interviewiq.entity.Answer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
  /** Finds the latest answer previously saved by a candidate for the same question. */
  java.util.Optional<Answer> findFirstByUserIdAndQuestionIdOrderBySubmittedAtDesc(
      Long userId, Long questionId);

  /**
   * Finds answers for the authenticated user whose question IDs are in the supplied interview
   * question set.
   */
  java.util.List<Answer> findAllByUserIdAndQuestionIdIn(
      Long userId, java.util.Collection<Long> questionIds);
}
