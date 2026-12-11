package com.interviewiq.repository;

import com.interviewiq.entity.Evaluation;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EvaluationRepository extends JpaRepository<Evaluation, Long> {
  /** Finds all interview-level and per-answer evaluations for the supplied interviews. */
  List<Evaluation> findByInterviewIdIn(Collection<Long> interviewIds);

  /** Finds the newest interview-level evaluation, excluding per-answer evaluation rows. */
  java.util.Optional<Evaluation> findFirstByInterviewIdAndAnswerIdIsNullOrderByCreatedAtDesc(
      Long interviewId);
}
