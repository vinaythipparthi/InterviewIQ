package com.interviewiq.exception;

import java.time.Instant;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(AiProviderException.class)
  @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
  /** Converts AI provider failures into a safe HTTP 503 response for the frontend. */
  public Map<String, Object> aiUnavailable(AiProviderException e) {
    return body(503, "The AI service is temporarily unavailable. Please try again.");
  }

  @ExceptionHandler({ResourceNotFoundException.class, NoResourceFoundException.class})
  @ResponseStatus(HttpStatus.NOT_FOUND)
  /** Converts missing-resource exceptions into HTTP 404 JSON responses. */
  public Map<String, Object> notFound(Exception e) {
    return body(404, e.getMessage());
  }

  @ExceptionHandler({BadRequestException.class, IllegalArgumentException.class})
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  /** Converts invalid-request exceptions into HTTP 400 JSON responses. */
  public Map<String, Object> bad(Exception e) {
    return body(400, e.getMessage());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  /** Converts bean-validation errors into HTTP 400 responses with a concise validation message. */
  public Map<String, Object> invalid(MethodArgumentNotValidException e) {
    return body(
        400,
        e.getBindingResult().getFieldErrors().stream()
            .map(x -> x.getField() + ": " + x.getDefaultMessage())
            .toList()
            .toString());
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  /** Converts uncaught application exceptions into a generic HTTP 500 response. */
  public Map<String, Object> unexpected(Exception e) {
    return body(500, "The request could not be completed");
  }

  /** Builds the common JSON error body with a timestamp, status code, and message. */
  private Map<String, Object> body(int status, String message) {
    return Map.of(
        "timestamp",
        Instant.now().toString(),
        "status",
        status,
        "error",
        message == null ? "Request failed" : message);
  }
}
