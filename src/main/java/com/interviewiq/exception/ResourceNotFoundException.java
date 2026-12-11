package com.interviewiq.exception;

public class ResourceNotFoundException extends RuntimeException {
  /** Creates an exception representing a missing or inaccessible resource. */
  public ResourceNotFoundException(String message) {
    super(message);
  }
}
