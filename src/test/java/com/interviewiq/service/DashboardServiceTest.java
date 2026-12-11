package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.interviewiq.entity.Evaluation;
import com.interviewiq.entity.Interview;
import com.interviewiq.entity.User;
import com.interviewiq.repository.EvaluationRepository;
import com.interviewiq.repository.InterviewRepository;
import com.interviewiq.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DashboardServiceTest {
  private final InterviewRepository interviews = mock(InterviewRepository.class);
  private final EvaluationRepository evaluations = mock(EvaluationRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final DashboardService service = new DashboardService(interviews, evaluations, users);

  /** Verifies the dashboard uses saved scores and actual evaluation feedback. */
  @Test
  void buildsDashboardFromCompletedInterviewsAndSavedFeedback() {
    User user = new User();
    user.setId(3L);
    Interview interview = new Interview();
    interview.setId(22L);
    interview.setFinalScore(80);
    interview.setDuration(20);
    interview.setCompletedAt(LocalDateTime.now());
    interview.setRole("Java Developer");
    interview.setDifficulty("MEDIUM");
    Evaluation summary = new Evaluation();
    summary.setStrengths("Clear explanations; Problem solving");
    summary.setWeaknesses("SQL depth");

    when(users.findByEmail("candidate@example.com")).thenReturn(Optional.of(user));
    when(interviews.findAllByUserIdOrderByCreatedAtDesc(3L)).thenReturn(List.of(interview));
    when(evaluations.findByInterviewIdIn(List.of(22L))).thenReturn(List.of(summary));

    var dashboard = service.buildDashboard("candidate@example.com");

    assertEquals(1, dashboard.getTotalInterviews());
    assertEquals(80, dashboard.getAverageScore());
    assertEquals("20m", dashboard.getTotalPracticeTime());
    assertEquals("Clear explanations", dashboard.getStrengths().get(0).getName());
    assertEquals("SQL depth", dashboard.getWeakAreas().get(0).getName());
  }
}
