package com.interviewiq.exception;

import static org.junit.jupiter.api.Assertions.*;

import com.google.genai.errors.ApiException;
import org.junit.jupiter.api.Test;

class AiProviderExceptionTest {
  /** Provider errors remain identifiable after multiple layers add context. */
  @Test
  void findsQuotaErrorThroughWrappedCauses() {
    var provider = new ApiException(429, "RESOURCE_EXHAUSTED", "private-provider-payload");
    var error = new AiProviderException("question failed", new RuntimeException(provider));
    assertEquals(429, error.providerStatus());
    assertTrue(error.userMessage().contains("quota"));
    assertFalse(error.userMessage().contains("private-provider-payload"));
  }

  /** Invalid keys must produce credential guidance rather than an overload message. */
  @Test
  void distinguishesInvalidKeyFromOverload() {
    var invalidKey =
        new AiProviderException(
            "request failed",
            new ApiException(400, "INVALID_ARGUMENT", "API key not valid. secret-value"));
    var overloaded =
        new AiProviderException(
            "request failed", new ApiException(503, "UNAVAILABLE", "private-provider-payload"));
    assertTrue(invalidKey.userMessage().contains("Replace GEMINI_API_KEY"));
    assertFalse(invalidKey.userMessage().contains("secret-value"));
    assertTrue(overloaded.userMessage().contains("overloaded"));
  }

  /**
   * Permission failures should direct the operator to check access, without exposing provider data.
   */
  @Test
  void identifiesDeniedAccess() {
    var error =
        new AiProviderException(
            "request failed",
            new ApiException(403, "PERMISSION_DENIED", "private-provider-payload"));
    assertTrue(error.userMessage().contains("denied access"));
    assertFalse(error.userMessage().contains("private-provider-payload"));
  }

  /** Parser validation failures are separate from provider availability. */
  @Test
  void identifiesInvalidFormat() {
    var error =
        new AiProviderException("question failed", new IllegalArgumentException("private output"));
    assertEquals(0, error.providerStatus());
    assertTrue(error.userMessage().contains("response format"));
    assertFalse(error.userMessage().contains("private output"));
  }
}
