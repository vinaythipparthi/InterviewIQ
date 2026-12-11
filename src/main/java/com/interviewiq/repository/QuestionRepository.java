package com.interviewiq.repository;

import com.interviewiq.entity.Question;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository extends JpaRepository<Question, Long> {
  /** Finds all questions associated with an interview. */
  @org.springframework.data.jpa.repository.Query(
      "select q from Question q where q.interviewId = :interviewId order by q.questionOrder, q.id")
  List<Question> findByinterviewId(
      @org.springframework.data.repository.query.Param("interviewId") Long interviewId);

  /** Finds a question only when both its ID and interview ID match. */
  java.util.Optional<Question> findByIdAndInterviewId(Long id, Long interviewId);
}
