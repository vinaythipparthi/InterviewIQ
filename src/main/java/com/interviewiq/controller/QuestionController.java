package com.interviewiq.controller;

import com.interviewiq.entity.Question;
import com.interviewiq.service.QuestionService;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interviews/{interviewId}")
public class QuestionController {
  private final QuestionService service;

  /** Stores QuestionService for ownership checks, question retrieval, and AI generation. */
  public QuestionController(QuestionService service) {
    this.service = service;
  }

  /** Loads the authenticated user's interview questions and maps them to response objects. */
  @GetMapping("/questions")
  public List<QuestionResponse> list(Authentication auth, @PathVariable Long interviewId) {
    return service.getQuestionsForInterview(auth.getName(), interviewId).stream()
        .map(QuestionResponse::from)
        .toList();
  }

  /** Generates and saves questions for the owned interview, then maps them to response objects. */
  @PostMapping("/generate-questions")
  public List<QuestionResponse> generate(Authentication auth, @PathVariable Long interviewId) {
    return service.generate(auth.getName(), interviewId).stream()
        .map(QuestionResponse::from)
        .toList();
  }

  /** Carries question details returned to the browser. */
  public record QuestionResponse(
      Long id,
      String text,
      String expectedConcepts,
      String difficultyLevel,
      Integer questionOrder) {
    /** Maps a Question entity into the public response shape. */
    static QuestionResponse from(Question question) {
      return new QuestionResponse(
          question.getId(),
          question.getQuestionText(),
          question.getExpectedConcepts(),
          question.getDifficultyLevel(),
          question.getQuestionOrder());
    }
  }
}
