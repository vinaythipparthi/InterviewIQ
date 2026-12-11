package com.interviewiq.service;

import com.interviewiq.entity.Interview;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.InterviewRepository;
import com.interviewiq.repository.ResumeRepository;
import com.interviewiq.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InterviewService {
  private final InterviewRepository interviews;
  private final UserRepository users;
  private final ResumeRepository resumes;

  /** Stores the repositories used to access interviews, users, and resumes. */
  public InterviewService(
      InterviewRepository interviews, UserRepository users, ResumeRepository resumes) {
    this.interviews = interviews;
    this.users = users;
    this.resumes = resumes;
  }

  /** Confirms ownership of the account and optional resume, then saves a new interview. */
  @Transactional
  public Interview create(
      String email,
      String role,
      String experienceLevel,
      String difficulty,
      Integer duration,
      String technology,
      String type,
      Long resumeId) {
    var user =
        users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    if (resumeId != null) {
      resumes
          .findByIdAndUserEmail(resumeId, email)
          .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
    }

    Interview interview = new Interview();
    interview.setUserId(user.getId());
    interview.setResumeId(resumeId);
    interview.setRole(role);
    interview.setExperienceLevel(experienceLevel);
    interview.setDifficulty(difficulty);
    interview.setDuration(duration);
    interview.setTechnology(technology);
    interview.setInterviewType(type == null ? "MIXED" : type);
    interview.setStatus("CREATED");
    return interviews.save(interview);
  }

  /** Returns the authenticated user's interviews, newest first. */
  public List<Interview> list(String email) {
    return interviews.findAllByUserIdOrderByCreatedAtDesc(userId(email));
  }

  /** Loads an interview only when it belongs to the authenticated user. */
  public Interview get(String email, Long id) {
    return interviews
        .findByIdAndUserId(id, userId(email))
        .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
  }

  /** Changes an owned interview from CREATED to IN_PROGRESS and saves the change. */
  @Transactional
  public Interview start(String email, Long id) {
    Interview interview = get(email, id);
    if (!"CREATED".equals(interview.getStatus())) {
      throw new IllegalArgumentException("Only created interviews can be started");
    }
    interview.setStatus("IN_PROGRESS");
    return interviews.save(interview);
  }

  /** Validates completion state and score, records completion data, and saves the interview. */
  @Transactional
  public Interview finish(String email, Long id, Integer finalScore) {
    Interview interview = get(email, id);
    String status = interview.getStatus();
    if (!"IN_PROGRESS".equals(status) && !"CREATED".equals(status) && !"COMPLETED".equals(status)) {
      throw new IllegalArgumentException("Interview cannot be completed in its current state");
    }
    if (finalScore != null && (finalScore < 0 || finalScore > 100)) {
      throw new IllegalArgumentException("Final score must be from 0 to 100");
    }

    if (finalScore != null) interview.setFinalScore(finalScore);
    if (interview.getCompletedAt() == null) {
      interview.setCompletedAt(LocalDateTime.now());
    }
    interview.setStatus("COMPLETED");
    return interviews.save(interview);
  }

  /** Finds an account by email and returns its ID for ownership-scoped repository queries. */
  private Long userId(String email) {
    return users
        .findByEmail(email)
        .orElseThrow(() -> new ResourceNotFoundException("User not found"))
        .getId();
  }
}
