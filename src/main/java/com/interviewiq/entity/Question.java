package com.interviewiq.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "questions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Question {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "interview_id")
  private Long interviewId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "interview_id", insertable = false, updatable = false)
  private Interview interview;

  @Column(length = 5000)
  private String questionText;

  @Column(length = 2000)
  private String expectedConcepts;

  private String difficultyLevel;
  private Integer questionOrder;
}
