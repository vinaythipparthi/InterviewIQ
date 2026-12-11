package com.interviewiq.controller;

import com.interviewiq.ai.AiFeedbackGenerator;
import com.interviewiq.entity.Answer;
import com.interviewiq.entity.Evaluation;
import com.interviewiq.entity.Question;
import com.interviewiq.exception.BadRequestException;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.AnswerRepository;
import com.interviewiq.repository.EvaluationRepository;
import com.interviewiq.repository.QuestionRepository;
import com.interviewiq.repository.UserRepository;
import com.interviewiq.service.EvaluationService;
import com.interviewiq.service.InterviewService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/interviews/{interviewId}")
public class EvaluationController {
  private final InterviewService interviews;
  private final UserRepository users;
  private final QuestionRepository questions;
  private final AnswerRepository answers;
  private final EvaluationRepository evaluations;
  private final EvaluationService evaluator;
  private final AiFeedbackGenerator feedbackGenerator;

  /** Stores the services and repositories used by the evaluation endpoints. */
  public EvaluationController(
      InterviewService interviews,
      UserRepository users,
      QuestionRepository questions,
      AnswerRepository answers,
      EvaluationRepository evaluations,
      EvaluationService evaluator,
      AiFeedbackGenerator feedbackGenerator) {
    this.interviews = interviews;
    this.users = users;
    this.questions = questions;
    this.answers = answers;
    this.evaluations = evaluations;
    this.evaluator = evaluator;
    this.feedbackGenerator = feedbackGenerator;
  }

  /** Loads owned answers, evaluates them, saves the summary, and marks the interview complete. */
  @PostMapping("/evaluate")
  public EvaluationResponse evaluate(
      Authentication authentication, @PathVariable Long interviewId) {
    String email = authentication.getName();
    interviews.get(email, interviewId);

    Long userId =
        users
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"))
            .getId();
    List<Question> interviewQuestions = questions.findByinterviewId(interviewId);
    if (interviewQuestions.isEmpty()) {
      throw new BadRequestException("Generate interview questions before evaluation");
    }

    List<Long> questionIds = interviewQuestions.stream().map(Question::getId).toList();
    List<Answer> submittedAnswers = answers.findAllByUserIdAndQuestionIdIn(userId, questionIds);
    if (submittedAnswers.isEmpty()) {
      throw new BadRequestException("Submit at least one answer before evaluation");
    }

    Map<Long, Question> questionsById = new HashMap<>();
    for (Question question : interviewQuestions) {
      questionsById.put(question.getId(), question);
    }

    List<EvaluationService.QA> pairs =
        submittedAnswers.stream().map(answer -> toQuestionAnswer(answer, questionsById)).toList();
    EvaluationService.OverallResult result = evaluator.evaluateAnswerPairs(pairs);
    Evaluation savedEvaluation = evaluator.saveInterviewEvaluation(interviewId, result);
    interviews.finish(email, interviewId, result.score);
    return EvaluationResponse.from(savedEvaluation, result);
  }

  /** Returns the latest saved summary after confirming the interview belongs to the caller. */
  @GetMapping("/evaluation")
  public EvaluationResponse get(Authentication authentication, @PathVariable Long interviewId) {
    interviews.get(authentication.getName(), interviewId);
    Evaluation evaluation =
        evaluations
            .findFirstByInterviewIdAndAnswerIdIsNullOrderByCreatedAtDesc(interviewId)
            .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found"));
    return EvaluationResponse.from(evaluation);
  }

  /** Generates additional written feedback from the saved interview evaluation. */
  @GetMapping("/feedback")
  public Object feedback(Authentication authentication, @PathVariable Long interviewId) {
    EvaluationResponse evaluation = get(authentication, interviewId);
    String report =
        "Score: "
            + evaluation.overallScore()
            + ". Strengths: "
            + evaluation.strengths()
            + ". Weaknesses: "
            + evaluation.weaknesses()
            + ". Recommendations: "
            + evaluation.recommendations();
    return feedbackGenerator.generate(report);
  }

  /** Joins one saved answer to its question details for the evaluator. */
  private EvaluationService.QA toQuestionAnswer(Answer answer, Map<Long, Question> questionsById) {
    Question question = questionsById.get(answer.getQuestionId());
    if (question == null) {
      throw new BadRequestException("An answer refers to a question outside this interview");
    }
    return new EvaluationService.QA(
        question.getQuestionText(),
        question.getExpectedConcepts(),
        answer.getAnswerText(),
        answer.getId());
  }

  /** Maps persisted evaluation fields and current-generation metrics to an API response. */
  public record EvaluationResponse(
      Long interviewId,
      Integer overallScore,
      Integer technicalScore,
      Integer communicationScore,
      String strengths,
      String weaknesses,
      String recommendations,
      Integer fillerWords,
      String relevance) {

    /** Maps saved fields when current AI metrics are not available. */
    static EvaluationResponse from(Evaluation evaluation) {
      return from(
          evaluation,
          evaluation.getFillerWords() == null ? 0 : evaluation.getFillerWords(),
          evaluation.getRelevance() == null ? "medium" : evaluation.getRelevance());
    }

    /** Adds the metrics produced during the current evaluation request. */
    static EvaluationResponse from(Evaluation evaluation, EvaluationService.OverallResult result) {
      return from(evaluation, result.fillerWords, result.relevance);
    }

    private static EvaluationResponse from(
        Evaluation evaluation, int fillerWords, String relevance) {
      return new EvaluationResponse(
          evaluation.getInterviewId(),
          evaluation.getScore(),
          evaluation.getTechnicalScore(),
          evaluation.getCommunicationScore(),
          evaluation.getStrengths(),
          evaluation.getWeaknesses(),
          evaluation.getRecommendations(),
          fillerWords,
          relevance);
    }
  }
}
