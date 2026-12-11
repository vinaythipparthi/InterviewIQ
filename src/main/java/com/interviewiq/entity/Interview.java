package com.interviewiq.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "interviews")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Interview {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String role;
  private String experienceLevel;
  private String difficulty;
  private Integer duration;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id", insertable = false, updatable = false)
  private User user;

  private String technology;

  @Column(name = "resume_id")
  private Long resumeId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "resume_id", insertable = false, updatable = false)
  private Resume resume;

  private String interviewType = "MIXED";
  private String status = "CREATED";
  private LocalDateTime createdAt = LocalDateTime.now();

  private Integer finalScore;
  private LocalDateTime completedAt;
}
