package com.interviewiq.repository;

import com.interviewiq.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
  /** Finds a user's interviews ordered newest first. */
  java.util.List<Interview> findAllByUserIdOrderByCreatedAtDesc(Long userId);

  /** Finds an interview only when both its ID and owner ID match. */
  java.util.Optional<Interview> findByIdAndUserId(Long id, Long userId);
}
