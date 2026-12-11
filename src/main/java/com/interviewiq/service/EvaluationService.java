package com.interviewiq.service;

import com.interviewiq.ai.AiAnswerEvaluator;
import com.interviewiq.entity.Evaluation;
import com.interviewiq.repository.EvaluationRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Evaluates answer pairs, combines feedback, and stores the evaluation records. */
@Service
public class EvaluationService {
  private final AiAnswerEvaluator aiEvaluator;
  private final EvaluationRepository evaluationRepository;

  /** Stores the AI evaluator and repository used for evaluation. */
  public EvaluationService(
      AiAnswerEvaluator aiEvaluator, EvaluationRepository evaluationRepository) {
    this.aiEvaluator = aiEvaluator;
    this.evaluationRepository = evaluationRepository;
  }

  /** Evaluates each answer, averages scores, totals filler words, and saves per-answer results. */
  public OverallResult evaluateAnswerPairs(List<QA> pairs) {
    OverallResult result = new OverallResult();
    if (pairs == null || pairs.isEmpty()) {
      result.weaknesses.add("No answers were provided");
      result.recommendations.add("Complete the interview before evaluating");
      return result;
    }

    int scoreTotal = 0;
    int confidenceTotal = 0;
    int fillerWordTotal = 0;
    int evaluatedCount = 0;
    Map<String, Integer> relevanceCounts = new HashMap<>();
    List<Evaluation> answerEvaluations = new ArrayList<>();

    List<AIService.EvaluationInput> inputs =
        pairs.stream()
            .map(pair ->
                new AIService.EvaluationInput(
                    pair.questionText, pair.expectedConcepts, pair.answerText))
            .toList();
    List<AIService.AIEvaluation> evaluations = aiEvaluator.evaluateAll(inputs);
    if (evaluations.size() != pairs.size()) {
      throw new IllegalStateException("The AI evaluator returned an incomplete result");
    }

    for (int index = 0; index < pairs.size(); index++) {
      QA pair = pairs.get(index);
      AIService.AIEvaluation evaluation = evaluations.get(index);

      evaluatedCount++;
      scoreTotal += evaluation.score;
      confidenceTotal += evaluation.confidence;
      fillerWordTotal += evaluation.fillerWords;
      if (evaluation.relevance != null) {
        relevanceCounts.merge(evaluation.relevance, 1, Integer::sum);
      }
      result.strengths.addAll(evaluation.strengths);
      result.weaknesses.addAll(evaluation.weaknesses);
      result.recommendations.addAll(evaluation.recommendations);

      if (pair.answerId != null) {
        Evaluation savedAnswer = new Evaluation();
        savedAnswer.setAnswerId(pair.answerId);
        savedAnswer.setScore(evaluation.score);
        savedAnswer.setFeedback("AI score " + evaluation.score);
        answerEvaluations.add(savedAnswer);
      }
    }

    if (evaluatedCount == 0) {
      result.weaknesses.add("No answers could be evaluated");
      return result;
    }

    result.score = scoreTotal / evaluatedCount;
    result.confidence = confidenceTotal / evaluatedCount;
    result.fillerWords = fillerWordTotal;
    result.relevance =
        relevanceCounts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("medium");
    if (!answerEvaluations.isEmpty()) {
      evaluationRepository.saveAll(answerEvaluations);
    }
    return result;
  }

  /** Saves the interview-level summary with scores and combined written feedback. */
  public Evaluation saveInterviewEvaluation(Long interviewId, OverallResult result) {
    Evaluation evaluation = new Evaluation();
    evaluation.setInterviewId(interviewId);
    evaluation.setScore(result.score);
    evaluation.setTechnicalScore(result.score);
    evaluation.setCommunicationScore(result.confidence);
    evaluation.setFillerWords(result.fillerWords);
    evaluation.setRelevance(result.relevance);
    evaluation.setStrengths(String.join("; ", result.strengths));
    evaluation.setWeaknesses(String.join("; ", result.weaknesses));
    evaluation.setRecommendations(String.join("; ", result.recommendations));
    evaluation.setFeedback("Interview performance summary");
    return evaluationRepository.save(evaluation);
  }

  /**
   * Stores the question, expected concepts, answer text, and saved answer ID used for evaluation.
   */
  public static class QA {
    public final String questionText;
    public final String expectedConcepts;
    public final String answerText;
    public final Long answerId;

    public QA(String questionText, String expectedConcepts, String answerText, Long answerId) {
      this.questionText = questionText == null ? "" : questionText;
      this.expectedConcepts = expectedConcepts == null ? "" : expectedConcepts;
      this.answerText = answerText == null ? "" : answerText;
      this.answerId = answerId;
    }
  }

  /** Holds the aggregate score, communication data, and written feedback shown to the candidate. */
  public static class OverallResult {
    public int score;
    public int fillerWords;
    public int confidence;
    public String relevance = "medium";
    public List<String> strengths = new ArrayList<>();
    public List<String> weaknesses = new ArrayList<>();
    public List<String> recommendations = new ArrayList<>();
  }
}
