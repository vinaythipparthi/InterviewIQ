package com.interviewiq.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Table(name = "resumes", indexes = @Index(name = "idx_resume_user", columnList = "user_id"))
@Getter
@Setter
@NoArgsConstructor
public class Resume {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  private User user;

  @Column(nullable = false)
  private String fileName;

  @Column(nullable = false)
  private String filePath;

  @Lob private String extractedText;
  @Lob private String extractedSkills;

  @Column(nullable = false)
  private LocalDateTime uploadedAt = LocalDateTime.now();
}
