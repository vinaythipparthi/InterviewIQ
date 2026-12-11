package com.interviewiq.repository;

import com.interviewiq.entity.Resume;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
  List<Resume> findAllByUserEmailOrderByUploadedAtDesc(String email);

  Optional<Resume> findByIdAndUserEmail(Long id, String email);
}
