package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.interviewiq.entity.Interview;
import com.interviewiq.entity.Question;
import com.interviewiq.entity.User;
import com.interviewiq.exception.BadRequestException;
import com.interviewiq.repository.AnswerRepository;
import com.interviewiq.repository.InterviewRepository;
import com.interviewiq.repository.QuestionRepository;
import com.interviewiq.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AnswerServiceTest {
  private final AnswerRepository answers = mock(AnswerRepository.class);
  private final QuestionRepository questions = mock(QuestionRepository.class);
  private final InterviewRepository interviews = mock(InterviewRepository.class);
  private final UserRepository users = mock(UserRepository.class);
  private final AnswerService service = new AnswerService(answers, questions, interviews, users);

  /** Verifies an owned question accepts an answer while its interview is in progress. */
  @Test
  void savesAnswerForOwnedActiveInterview() {
    User user = new User();
    user.setId(4L);
    Question question = new Question();
    question.setId(12L);
    question.setInterviewId(9L);
    Interview interview = new Interview();
    interview.setStatus("IN_PROGRESS");

    when(users.findByEmail("candidate@example.com")).thenReturn(Optional.of(user));
    when(questions.findById(12L)).thenReturn(Optional.of(question));
    when(interviews.findByIdAndUserId(9L, 4L)).thenReturn(Optional.of(interview));
    when(answers.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    var saved = service.submit("candidate@example.com", 12L, "My answer");

    assertEquals(4L, saved.getUserId());
    assertEquals("My answer", saved.getAnswerText());
    verify(answers).save(any());
  }

  /** Verifies answers are rejected after the interview has ended. */
  @Test
  void rejectsAnswerAfterInterviewCompletes() {
    User user = new User();
    user.setId(4L);
    Question question = new Question();
    question.setInterviewId(9L);
    Interview interview = new Interview();
    interview.setStatus("COMPLETED");

    when(users.findByEmail("candidate@example.com")).thenReturn(Optional.of(user));
    when(questions.findById(12L)).thenReturn(Optional.of(question));
    when(interviews.findByIdAndUserId(9L, 4L)).thenReturn(Optional.of(interview));

    assertThrows(
        BadRequestException.class,
        () -> service.submit("candidate@example.com", 12L, "Late answer"));
    verify(answers, never()).save(any());
  }
}
