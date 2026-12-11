package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.interviewiq.entity.*;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InterviewServiceTest {
  /** Completing an interview again must preserve its previously evaluated score. */
  @Test
  void completionWithoutScorePreservesEvaluation() {
    var interviews = mock(InterviewRepository.class);
    var users = mock(UserRepository.class);
    User owner = new User();
    owner.setId(4L);
    Interview interview = new Interview();
    interview.setStatus("COMPLETED");
    interview.setFinalScore(85);
    when(users.findByEmail("a@example.com")).thenReturn(Optional.of(owner));
    when(interviews.findByIdAndUserId(9L, 4L)).thenReturn(Optional.of(interview));
    when(interviews.save(any())).thenAnswer(call -> call.getArgument(0));
    var service = new InterviewService(interviews, users, mock(ResumeRepository.class));
    assertEquals(85, service.finish("a@example.com", 9L, null).getFinalScore());
  }

  @Test
  void userCannotLoadAnotherOwnersInterview() {
    var interviews = mock(InterviewRepository.class);
    var users = mock(UserRepository.class);
    var resumes = mock(ResumeRepository.class);
    User u = new User();
    u.setId(4L);
    when(users.findByEmail("a@example.com")).thenReturn(Optional.of(u));
    when(interviews.findByIdAndUserId(9L, 4L)).thenReturn(Optional.empty());
    var service = new InterviewService(interviews, users, resumes);
    assertThrows(ResourceNotFoundException.class, () -> service.get("a@example.com", 9L));
  }

  @Test
  void creationAssociatesAuthenticatedOwner() {
    var interviews = mock(InterviewRepository.class);
    var users = mock(UserRepository.class);
    var resumes = mock(ResumeRepository.class);
    User u = new User();
    u.setId(4L);
    when(users.findByEmail("a@example.com")).thenReturn(Optional.of(u));
    when(interviews.save(any(Interview.class))).thenAnswer(i -> i.getArgument(0));
    var saved =
        new InterviewService(interviews, users, resumes)
            .create("a@example.com", "Engineer", "Mid", "MEDIUM", 30, "Java", "TECHNICAL", null);
    assertEquals(4L, saved.getUserId());
    verify(interviews).save(any());
  }
}
