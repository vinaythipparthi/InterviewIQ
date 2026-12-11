package com.interviewiq.ai;

import com.interviewiq.service.AIService;
import java.util.List;
import org.springframework.stereotype.Component;

/** Adapts answer question data to the shared AI scoring service. */
@Component
public class AiAnswerEvaluator {
  private final AIService aiService;

  /** Stores the shared AI service used for answer scoring. */
  public AiAnswerEvaluator(AIService aiService) {
    this.aiService = aiService;
  }

  /** Adds expected concepts to the question context and delegates scoring to AIService. */
  public AIService.AIEvaluation evaluate(String question, String expectedConcepts, String answer) {
    String questionContext = question + " Expected concepts: " + expectedConcepts;
    return aiService.evaluateWithAI(questionContext, answer);
  }

  /** Sends all interview answers to AIService together to reduce evaluation latency. */
  public List<AIService.AIEvaluation> evaluateAll(List<AIService.EvaluationInput> answers) {
    return aiService.evaluateAnswers(answers);
  }
}
