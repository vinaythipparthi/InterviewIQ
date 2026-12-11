package com.interviewiq.exception;

public class BadRequestException extends RuntimeException {
  /** Creates an exception representing invalid client input. */
  public BadRequestException(String message) {
    super(message);
  }
}
