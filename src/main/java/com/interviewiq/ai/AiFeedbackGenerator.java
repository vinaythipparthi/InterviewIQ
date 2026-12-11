package com.interviewiq.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewiq.exception.AiProviderException;
import com.interviewiq.service.AIService;
import org.springframework.stereotype.Component;

/** Generates structured strengths, weaknesses, and recommendations from an evaluation report. */
@Component
public class AiFeedbackGenerator {
  private final AIService aiService;
  private final ObjectMapper mapper;

  /** Stores the AI client and JSON parser used for feedback generation. */
  public AiFeedbackGenerator(AIService aiService, ObjectMapper mapper) {
    this.aiService = aiService;
    this.mapper = mapper;
  }

  /**
   * Requests feedback JSON, validates that it is an object, and wraps provider or parsing errors.
   */
  public JsonNode generate(String report) {
    String prompt =
        "Generate interview feedback as JSON fields strengths, weaknesses, "
            + "recommendations, learningAreas. Evidence:\n"
            + report;
    try {
      JsonNode response = mapper.readTree(aiService.askForJson(prompt));
      if (!response.isObject()) {
        throw new IllegalArgumentException("Malformed feedback");
      }
      return response;
    } catch (Exception error) {
      throw new AiProviderException(
          "Gemini feedback generation failed or returned invalid JSON", error);
    }
  }
}
