package com.interviewiq.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "evaluations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Evaluation {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "answer_id")
  private Long answerId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "answer_id", insertable = false, updatable = false)
  private Answer answer;

  private Integer score;

  @Column(length = 500)
  private String feedback;

  @Column(name = "interview_id")
  private Long interviewId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "interview_id", insertable = false, updatable = false)
  private Interview interview;

  private Integer technicalScore;
  private Integer communicationScore;
  private Integer fillerWords;
  private String relevance;
  @Lob private String strengths;
  @Lob private String weaknesses;
  @Lob private String recommendations;
  private LocalDateTime createdAt = LocalDateTime.now();
}
