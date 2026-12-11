package com.interviewiq.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.google.genai.errors.ApiException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.Locale;

public class AiProviderException extends RuntimeException {
  /** Wraps an AI provider failure and preserves its cause for diagnosis. */
  public AiProviderException(String message, Throwable cause) {
    super(message, cause);
  }

  /** Finds Google's HTTP status even when Spring AI and feature helpers wrap the original error. */
  public int providerStatus() {
    for (Throwable cause = this; cause != null; cause = cause.getCause()) {
      if (cause instanceof ApiException provider) return provider.code();
    }
    return 0;
  }

  /**
   * Returns only fixed, safe descriptions; never sends provider payloads, prompts, or keys to
   * clients.
   */
  public String userMessage() {
    int status = providerStatus();
    if (status == 401)
      return "Gemini rejected the API credentials. Update GEMINI_API_KEY in Render.";
    if (status == 403)
      return "Gemini denied access. Check the API key's permissions, project eligibility, and model"
                 + " access in Google AI Studio.";
    if (status == 404)
      return "The configured Gemini model is unavailable. Check GEMINI_MODEL and model access in"
                 + " Google AI Studio.";
    if (status == 429)
      return "Gemini's rate limit or quota was reached. Check usage and limits in Google AI Studio"
                 + " before retrying.";
    if (status == 503) return "Gemini is overloaded right now. Please retry in a moment.";
    if (status >= 500) return "Gemini could not complete this request. Please retry in a moment.";

    for (Throwable cause = this; cause != null; cause = cause.getCause()) {
      if (cause instanceof ApiException provider && status == 400) {
        String details = String.valueOf(provider.message()).toLowerCase(Locale.ROOT);
        if (details.contains("api key") || details.contains("api_key")) {
          return "Gemini rejected the API key. Replace GEMINI_API_KEY in Render with an active"
                     + " Gemini API key.";
        }
        return "Gemini rejected the generation request. Check the selected model and AI"
                   + " configuration.";
      }
      if (cause instanceof SocketTimeoutException
          || cause instanceof java.util.concurrent.TimeoutException) {
        return "The Gemini request timed out. Please retry in a moment.";
      }
      if (cause instanceof UnknownHostException) {
        return "The server could not connect to Gemini. Check the service's network connection.";
      }
      if (cause instanceof JsonProcessingException || cause instanceof IllegalArgumentException) {
        return "Gemini returned an unexpected response format. Please retry generating the"
                   + " questions or evaluation.";
      }
    }
    return "The AI request could not finish. Check the Gemini request error in Render logs.";
  }
}
