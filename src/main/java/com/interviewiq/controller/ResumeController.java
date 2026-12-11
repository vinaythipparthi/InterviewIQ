package com.interviewiq.controller;

import com.interviewiq.entity.Resume;
import com.interviewiq.service.ResumeService;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {
  private final ResumeService service;

  /** Stores ResumeService for resume processing and ownership checks. */
  public ResumeController(ResumeService service) {
    this.service = service;
  }

  @PostMapping(value = "/upload", consumes = "multipart/form-data")
  @ResponseStatus(HttpStatus.CREATED)
  /**
   * Accepts the uploaded PDF, delegates validation and processing to ResumeService.upload, then
   * maps the saved resume.
   */
  public ResumeResponse upload(
      Authentication auth, @RequestPart("file") @NotNull MultipartFile file) {
    return ResumeResponse.from(service.upload(auth.getName(), file));
  }

  @GetMapping
  /** Loads the authenticated user's resumes through ResumeService.list and maps each result. */
  public List<ResumeResponse> list(Authentication auth) {
    return service.list(auth.getName()).stream().map(ResumeResponse::from).toList();
  }

  @GetMapping("/{id}")
  /** Loads one resume belonging to the authenticated user through ResumeService.get and maps it. */
  public ResumeResponse get(Authentication auth, @PathVariable Long id) {
    return ResumeResponse.from(service.get(auth.getName(), id));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  /** Delegates ownership checking and resume/file deletion to ResumeService.delete. */
  public void delete(Authentication auth, @PathVariable Long id) {
    service.delete(auth.getName(), id);
  }

  public record ResumeResponse(
      Long id,
      String fileName,
      String extractedText,
      String extractedSkills,
      LocalDateTime uploadedAt) {
    /** Maps a Resume entity into the response returned by resume endpoints. */
    static ResumeResponse from(Resume r) {
      return new ResumeResponse(
          r.getId(),
          r.getFileName(),
          r.getExtractedText(),
          r.getExtractedSkills(),
          r.getUploadedAt());
    }
  }
}
