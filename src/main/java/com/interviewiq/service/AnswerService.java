package com.interviewiq.service;

import com.interviewiq.entity.Answer;
import com.interviewiq.entity.Interview;
import com.interviewiq.entity.Question;
import com.interviewiq.exception.BadRequestException;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.AnswerRepository;
import com.interviewiq.repository.InterviewRepository;
import com.interviewiq.repository.QuestionRepository;
import com.interviewiq.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Saves answers after confirming the question belongs to the signed-in user and active interview.
 */
@Service
public class AnswerService {
  private final AnswerRepository answers;
  private final QuestionRepository questions;
  private final InterviewRepository interviews;
  private final UserRepository users;

  /** Stores the repositories used to validate answer ownership and persist submissions. */
  public AnswerService(
      AnswerRepository answers,
      QuestionRepository questions,
      InterviewRepository interviews,
      UserRepository users) {
    this.answers = answers;
    this.questions = questions;
    this.interviews = interviews;
    this.users = users;
  }

  /** Checks ownership and interview status before saving the candidate's answer. */
  @Transactional
  public Answer submit(String email, Long questionId, String text) {
    var user =
        users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    Question question =
        questions
            .findById(questionId)
            .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
    Interview interview =
        interviews
            .findByIdAndUserId(question.getInterviewId(), user.getId())
            .orElseThrow(() -> new ResourceNotFoundException("Question not found"));
    if (!"IN_PROGRESS".equals(interview.getStatus())) {
      throw new BadRequestException("This interview is not accepting answers");
    }

    // Reuse an existing response so retrying a timed-out submission won't create duplicates.
    Answer answer =
        answers
            .findFirstByUserIdAndQuestionIdOrderBySubmittedAtDesc(user.getId(), questionId)
            .orElseGet(Answer::new);
    answer.setQuestionId(questionId);
    answer.setUserId(user.getId());
    answer.setAnswerText(text);
    return answers.save(answer);
  }
}
