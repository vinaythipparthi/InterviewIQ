package com.interviewiq.controller;

import com.interviewiq.entity.Interview;
import com.interviewiq.enums.DifficultyLevel;
import com.interviewiq.enums.InterviewType;
import com.interviewiq.service.InterviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {
  private final InterviewService service;

  /** Stores InterviewService for interview creation, lookup, and state changes. */
  public InterviewController(InterviewService service) {
    this.service = service;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  /**
   * Validates interview setup, passes the authenticated owner and setup fields to
   * InterviewService.create, then maps the created interview.
   */
  public InterviewResponse create(Authentication auth, @Valid @RequestBody CreateInterview input) {
    return InterviewResponse.from(
        service.create(
            auth.getName(),
            input.jobRole(),
            input.experienceLevel(),
            input.difficulty().name(),
            input.duration(),
            input.technology(),
            input.interviewType().name(),
            input.resumeId()));
  }

  @GetMapping
  /**
   * Loads the authenticated user's interviews through InterviewService.list and maps each entity to
   * an API response.
   */
  public List<InterviewResponse> list(Authentication auth) {
    return service.list(auth.getName()).stream().map(InterviewResponse::from).toList();
  }

  @GetMapping("/{id}")
  /**
   * Loads one interview owned by the authenticated user through InterviewService.get and maps it to
   * an API response.
   */
  public InterviewResponse get(Authentication auth, @PathVariable Long id) {
    return InterviewResponse.from(service.get(auth.getName(), id));
  }

  @PostMapping("/{id}/start")
  /**
   * Requests the owned interview's state transition through InterviewService.start and maps the
   * updated interview.
   */
  public InterviewResponse start(Authentication auth, @PathVariable Long id) {
    return InterviewResponse.from(service.start(auth.getName(), id));
  }

  @PostMapping("/{id}/complete")
  /**
   * Requests completion through InterviewService.finish without a score and maps the updated
   * interview.
   */
  public InterviewResponse complete(Authentication auth, @PathVariable Long id) {
    return InterviewResponse.from(service.finish(auth.getName(), id, null));
  }

  public record CreateInterview(
      @NotBlank @Size(max = 120) String jobRole,
      @NotBlank @Size(max = 100) String technology,
      @NotNull DifficultyLevel difficulty,
      @NotNull InterviewType interviewType,
      @NotBlank String experienceLevel,
      @NotNull @Min(5) @Max(180) Integer duration,
      Long resumeId) {}

  public record InterviewResponse(
      Long id,
      String jobRole,
      String technology,
      String difficulty,
      String interviewType,
      String status,
      Integer score,
      LocalDateTime createdAt,
      LocalDateTime completedAt) {
    /** Maps an Interview entity into the response returned by interview endpoints. */
    static InterviewResponse from(Interview i) {
      return new InterviewResponse(
          i.getId(),
          i.getRole(),
          i.getTechnology(),
          i.getDifficulty(),
          i.getInterviewType(),
          i.getStatus(),
          i.getFinalScore(),
          i.getCreatedAt(),
          i.getCompletedAt());
    }
  }
}
