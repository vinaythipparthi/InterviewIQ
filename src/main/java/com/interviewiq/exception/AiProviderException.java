package com.interviewiq.exception;

public class AiProviderException extends RuntimeException {
  /** Wraps an AI provider failure and preserves its cause for diagnosis. */
  public AiProviderException(String message, Throwable cause) {
    super(message, cause);
  }
}
