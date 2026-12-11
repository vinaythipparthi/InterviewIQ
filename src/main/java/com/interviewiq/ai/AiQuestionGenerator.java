package com.interviewiq.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewiq.exception.AiProviderException;
import com.interviewiq.service.AIService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Generates and validates interview questions using role, technology, and resume context. */
@Component
public class AiQuestionGenerator {
  private final AIService aiService;
  private final ObjectMapper mapper;

  /** Stores the AI client and JSON parser used to create question records. */
  public AiQuestionGenerator(AIService aiService, ObjectMapper mapper) {
    this.aiService = aiService;
    this.mapper = mapper;
  }

  /** Requests question objects from Gemini and returns only entries with both required fields. */
  public List<QuestionDraft> generate(
      String role, String technology, String difficulty, String resumeText, int count) {
    String prompt =
        "Generate exactly "
            + count
            + " distinct mock-interview question objects as a JSON array. "
            + "Each object must have question and expectedConcepts (short string). Role: "
            + role
            + ". Technology: "
            + technology
            + ". Difficulty: "
            + difficulty
            + ". Candidate resume: "
            + resumeText;
    try {
      JsonNode response = mapper.readTree(aiService.askForJson(prompt));
      if (!response.isArray() || response.isEmpty()) {
        throw new IllegalArgumentException("Expected question array");
      }

      List<QuestionDraft> questions = new ArrayList<>();
      for (JsonNode item : response) {
        String question = item.path("question").asText("").trim();
        String concepts = item.path("expectedConcepts").asText("").trim();
        if (!question.isEmpty() && !concepts.isEmpty()) {
          questions.add(new QuestionDraft(question, concepts));
        }
      }
      if (questions.isEmpty()) {
        throw new IllegalArgumentException("No valid question objects");
      }
      return questions;
    } catch (Exception error) {
      throw new AiProviderException(
          "Gemini question generation failed or returned invalid JSON", error);
    }
  }

  /** Holds one generated question and the concepts used to evaluate its answer. */
  public record QuestionDraft(String question, String expectedConcepts) {}
}
