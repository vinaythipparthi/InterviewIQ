package com.interviewiq.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewiq.exception.AiProviderException;
import com.interviewiq.service.AIService;
import org.springframework.stereotype.Component;

/** Extracts structured candidate skills and background from resume text. */
@Component
public class AiResumeAnalyzer {
  private final AIService aiService;
  private final ObjectMapper mapper;

  /** Stores the AI client and JSON parser used for resume analysis. */
  public AiResumeAnalyzer(AIService aiService, ObjectMapper mapper) {
    this.aiService = aiService;
    this.mapper = mapper;
  }

  /**
   * Requests resume analysis, checks the required skills array, and wraps provider or parsing
   * failures.
   */
  public JsonNode analyze(String text) {
    String prompt =
        "Extract resume skills, years of experience, education, and technologies. Respond as JSON"
            + " with arrays skills, education, technologies and string experience. Resume:\n"
            + text;
    try {
      JsonNode response = mapper.readTree(aiService.askForJson(prompt));
      if (!response.isObject() || !response.path("skills").isArray()) {
        throw new IllegalArgumentException("Malformed resume analysis");
      }
      return response;
    } catch (Exception error) {
      throw new AiProviderException(
          "Gemini resume analysis failed or returned invalid JSON", error);
    }
  }
}
