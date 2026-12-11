package com.interviewiq.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewiq.ai.AiResumeAnalyzer;
import com.interviewiq.entity.Resume;
import com.interviewiq.exception.AiProviderException;
import com.interviewiq.exception.BadRequestException;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.ResumeRepository;
import com.interviewiq.repository.UserRepository;
import com.interviewiq.util.FileStorageUtil;
import com.interviewiq.util.ResumeParserUtil;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Coordinates resume validation, text extraction, AI analysis, storage, and ownership checks. */
@Service
public class ResumeService {
  private static final long MAX_BYTES = 5 * 1024 * 1024;

  private final ResumeRepository resumes;
  private final UserRepository users;
  private final FileStorageUtil storage;
  private final ResumeParserUtil parser;
  private final AiResumeAnalyzer analyzer;
  private final ObjectMapper mapper;

  /** Stores repositories and helpers used to process resumes. */
  public ResumeService(
      ResumeRepository resumes,
      UserRepository users,
      FileStorageUtil storage,
      ResumeParserUtil parser,
      AiResumeAnalyzer analyzer,
      ObjectMapper mapper) {
    this.resumes = resumes;
    this.users = users;
    this.storage = storage;
    this.parser = parser;
    this.analyzer = analyzer;
    this.mapper = mapper;
  }

  /** Validates and extracts a PDF, then saves it with Gemini skill analysis when available. */
  public Resume upload(String email, MultipartFile file) {
    if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
      throw new BadRequestException("Resume must be a non-empty PDF no larger than 5 MB");
    }

    String fileName = file.getOriginalFilename();
    if (fileName == null || !fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
      throw new BadRequestException("Only PDF resumes are supported");
    }

    byte[] content;
    try {
      content = file.getBytes();
    } catch (IOException error) {
      throw new BadRequestException("Could not read the uploaded resume");
    }
    if (!isPdf(content)) {
      throw new BadRequestException("The uploaded file is not a valid PDF");
    }

    String extractedText;
    try {
      extractedText = parser.extract(content);
    } catch (IOException error) {
      throw new BadRequestException("Could not parse the uploaded PDF");
    }
    if (extractedText.isBlank()) {
      throw new BadRequestException("No readable text was found in the PDF");
    }

    var owner =
        users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    String filePath;
    try {
      filePath = storage.save(file);
    } catch (IOException error) {
      throw new IllegalStateException("Could not store the uploaded resume", error);
    }

    Resume resume = new Resume();
    resume.setUser(owner);
    resume.setFileName(fileName);
    resume.setFilePath(filePath);
    resume.setExtractedText(extractedText.substring(0, Math.min(extractedText.length(), 100_000)));
    resume.setExtractedSkills(analyzeSkills(extractedText));

    try {
      return resumes.save(resume);
    } catch (RuntimeException error) {
      deleteStoredFile(filePath, error);
      throw error;
    }
  }

  /**
   * Extracts skills when Gemini is available; a temporary outage does not discard a valid resume.
   */
  private String analyzeSkills(String text) {
    String analysisText = text.substring(0, Math.min(text.length(), 20_000));
    try {
      JsonNode analysis = analyzer.analyze(analysisText);
      return mapper.writeValueAsString(analysis);
    } catch (AiProviderException error) {
      return "{}";
    } catch (IOException error) {
      throw new IllegalStateException("Could not save resume analysis", error);
    }
  }

  /** Checks the PDF file signature instead of trusting the browser-supplied MIME type. */
  private boolean isPdf(byte[] content) {
    return content.length >= 5
        && content[0] == '%'
        && content[1] == 'P'
        && content[2] == 'D'
        && content[3] == 'F'
        && content[4] == '-';
  }

  /** Removes the stored file if saving its database record failed. */
  private void deleteStoredFile(String filePath, RuntimeException originalError) {
    try {
      storage.delete(filePath);
    } catch (IOException cleanupError) {
      originalError.addSuppressed(cleanupError);
    }
  }

  /** Lists resumes owned by the supplied email, newest first. */
  public List<Resume> list(String email) {
    return resumes.findAllByUserEmailOrderByUploadedAtDesc(email);
  }

  /** Loads one resume only when it belongs to the supplied email. */
  public Resume get(String email, Long id) {
    return resumes
        .findByIdAndUserEmail(id, email)
        .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
  }

  /** Deletes the owned resume file and its database record. */
  @Transactional
  public void delete(String email, Long id) {
    Resume resume = get(email, id);
    try {
      storage.delete(resume.getFilePath());
    } catch (IOException error) {
      throw new IllegalStateException("Could not delete resume file", error);
    }
    resumes.delete(resume);
  }
}
