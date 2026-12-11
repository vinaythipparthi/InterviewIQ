package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.interviewiq.ai.AiAnswerEvaluator;
import com.interviewiq.repository.EvaluationRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class EvaluationServiceTest {
  private final EvaluationRepository evaluations = mock(EvaluationRepository.class);

  /** Verifies averages, total filler words, relevance, and per-answer persistence. */
  @Test
  void aggregatesAnswerEvaluationsAndPersistsEachAnswer() {
    AiAnswerEvaluator ai =
        new AiAnswerEvaluator(null) {
          @Override
          public List<AIService.AIEvaluation> evaluateAll(List<AIService.EvaluationInput> answers) {
            return List.of(evaluation(80, 70, 2), evaluation(60, 50, 1));
          }
        };
    EvaluationService service = new EvaluationService(ai, evaluations);

    EvaluationService.OverallResult result =
        service.evaluateAnswerPairs(
            List.of(
                new EvaluationService.QA("Question 1", "Concept 1", "Answer 1", 11L),
                new EvaluationService.QA("Question 2", "Concept 2", "Answer 2", 12L)));

    assertEquals(70, result.score);
    assertEquals(60, result.confidence);
    assertEquals(3, result.fillerWords);
    assertEquals("medium", result.relevance);
    verify(evaluations).saveAll(anyList());
  }

  private AIService.AIEvaluation evaluation(int score, int confidence, int fillerWords) {
    AIService.AIEvaluation result = new AIService.AIEvaluation();
    result.score = score;
    result.confidence = confidence;
    result.fillerWords = fillerWords;
    result.relevance = "medium";
    return result;
  }
}
