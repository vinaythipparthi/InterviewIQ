package com.interviewiq.service;

import com.interviewiq.dto.DashboardResponse;
import com.interviewiq.entity.Evaluation;
import com.interviewiq.entity.Interview;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.EvaluationRepository;
import com.interviewiq.repository.InterviewRepository;
import com.interviewiq.repository.UserRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

/** Builds dashboard statistics from the signed-in user's saved interviews and evaluations. */
@Service
public class DashboardService {
  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

  private final InterviewRepository interviews;
  private final EvaluationRepository evaluations;
  private final UserRepository users;

  /** Stores the repositories used to load a user's interviews and saved feedback. */
  public DashboardService(
      InterviewRepository interviews, EvaluationRepository evaluations, UserRepository users) {
    this.interviews = interviews;
    this.evaluations = evaluations;
    this.users = users;
  }

  /** Loads completed interviews and combines their scores, feedback, and recent history. */
  public DashboardResponse buildDashboard(String email) {
    Long userId =
        users
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"))
            .getId();
    List<Interview> completed =
        interviews.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
            .filter(interview -> interview.getFinalScore() != null)
            .toList();

    if (completed.isEmpty()) {
      return emptyDashboard();
    }

    List<Long> interviewIds = completed.stream().map(Interview::getId).toList();
    List<Evaluation> summaries =
        evaluations.findByInterviewIdIn(interviewIds).stream()
            .filter(evaluation -> evaluation.getAnswerId() == null)
            .toList();
    int averageScore =
        (int) Math.round(completed.stream().mapToInt(Interview::getFinalScore).average().orElse(0));
    int bestScore = completed.stream().mapToInt(Interview::getFinalScore).max().orElse(0);
    int practiceMinutes =
        completed.stream()
            .mapToInt(interview -> interview.getDuration() == null ? 0 : interview.getDuration())
            .sum();

    return DashboardResponse.builder()
        .totalInterviews(completed.size())
        .averageScore(averageScore)
        .bestScore(bestScore)
        .totalPracticeTime(formatMinutes(practiceMinutes))
        .scoreTrend(buildScoreTrend(completed))
        .weakAreas(buildFeedbackMetrics(summaries, Evaluation::getWeaknesses))
        .strengths(buildFeedbackMetrics(summaries, Evaluation::getStrengths))
        .recentInterviews(buildRecentInterviews(completed))
        .build();
  }

  /** Returns an empty dashboard when the user has no scored interviews. */
  private DashboardResponse emptyDashboard() {
    return DashboardResponse.builder()
        .totalInterviews(0)
        .averageScore(0)
        .bestScore(0)
        .totalPracticeTime("0m")
        .scoreTrend(List.of())
        .weakAreas(List.of())
        .strengths(List.of())
        .recentInterviews(List.of())
        .build();
  }

  /** Formats minutes as a short hours-and-minutes label. */
  private String formatMinutes(int minutes) {
    if (minutes <= 0) return "0m";
    int hours = minutes / 60;
    int remainingMinutes = minutes % 60;
    return hours == 0 ? remainingMinutes + "m" : hours + "h " + remainingMinutes + "m";
  }

  /** Builds a score average for today and the previous six calendar days. */
  private List<DashboardResponse.TrendPoint> buildScoreTrend(List<Interview> completed) {
    LocalDate today = LocalDate.now();
    Map<LocalDate, List<Integer>> scoresByDate =
        completed.stream()
            .collect(
                Collectors.groupingBy(
                    interview ->
                        interview.getCompletedAt() == null
                            ? today
                            : interview.getCompletedAt().toLocalDate(),
                    Collectors.mapping(Interview::getFinalScore, Collectors.toList())));

    return IntStream.rangeClosed(0, 6)
        .mapToObj(offset -> today.minusDays(offset))
        .sorted()
        .map(date -> {
          List<Integer> scores = scoresByDate.getOrDefault(date, List.of());
          int average =
              (int) Math.round(scores.stream().mapToInt(Integer::intValue).average().orElse(0));
          return new DashboardResponse.TrendPoint(DATE_FORMAT.format(date), average);
        })
        .toList();
  }

  /** Counts actual saved strengths or weaknesses and scales the four most common to percentages. */
  private List<DashboardResponse.NamedValue> buildFeedbackMetrics(
      List<Evaluation> summaries, Function<Evaluation, String> feedbackText) {
    Map<String, Integer> counts = new LinkedHashMap<>();
    for (Evaluation evaluation : summaries) {
      String text = feedbackText.apply(evaluation);
      if (text == null || text.isBlank()) continue;
      for (String item : text.split(";")) {
        String label = item.trim();
        if (!label.isEmpty()) counts.merge(label, 1, Integer::sum);
      }
    }

    int highestCount = counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    if (highestCount == 0) return List.of();

    return counts.entrySet().stream()
        .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
        .limit(4)
        .map(entry ->
            new DashboardResponse.NamedValue(entry.getKey(), entry.getValue() * 100 / highestCount))
        .toList();
  }

  /** Converts the five newest completed interviews into compact dashboard rows. */
  private List<DashboardResponse.RecentInterviews> buildRecentInterviews(
      List<Interview> completed) {
    return completed.stream()
        .sorted(Comparator.comparingLong(Interview::getId).reversed())
        .limit(5)
        .map(interview -> {
          int score = interview.getFinalScore();
          String status = score >= 70 ? "Completed" : score >= 40 ? "Needs Review" : "Practiced";
          LocalDate date =
              interview.getCompletedAt() == null
                  ? interview.getCreatedAt().toLocalDate()
                  : interview.getCompletedAt().toLocalDate();
          return DashboardResponse.RecentInterviews.builder()
              .role(interview.getRole())
              .level(interview.getDifficulty())
              .date(DATE_FORMAT.format(date))
              .score(score)
              .status(status)
              .build();
        })
        .toList();
  }
}
