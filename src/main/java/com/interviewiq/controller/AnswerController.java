package com.interviewiq.controller;

import com.interviewiq.entity.Answer;
import com.interviewiq.service.AnswerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/questions/{questionId}/answers")
public class AnswerController {
  private final AnswerService service;

  /** Stores AnswerService, which checks ownership and persists candidate answers. */
  public AnswerController(AnswerService service) {
    this.service = service;
  }

  /** Submits an answer through AnswerService and maps the saved record to the API response. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AnswerResponse submit(
      Authentication auth, @PathVariable Long questionId, @Valid @RequestBody AnswerRequest input) {
    Answer answer = service.submit(auth.getName(), questionId, input.answerText());
    return AnswerResponse.from(answer);
  }

  /** Carries a candidate's answer text after request validation. */
  public record AnswerRequest(@NotBlank @Size(max = 5000) String answerText) {}

  /** Carries the saved answer fields returned by the submission endpoint. */
  public record AnswerResponse(
      Long id, Long questionId, String answerText, LocalDateTime submittedAt) {
    /** Maps a saved Answer entity to its public response fields. */
    static AnswerResponse from(Answer answer) {
      return new AnswerResponse(
          answer.getId(), answer.getQuestionId(), answer.getAnswerText(), answer.getSubmittedAt());
    }
  }
}
