package com.interviewiq.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewiq.ai.AiResumeAnalyzer;
import com.interviewiq.repository.*;
import com.interviewiq.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class ResumeServiceTest {
  @Test
  void rejectsNonPdfBeforePersistence() {
    var resumes = mock(ResumeRepository.class);
    var users = mock(UserRepository.class);
    var service =
        new ResumeService(
            resumes,
            users,
            new FileStorageUtil("./target/test-uploads"),
            new ResumeParserUtil(),
            new AiResumeAnalyzer(null, null),
            new ObjectMapper());
    var file = new MockMultipartFile("file", "resume.txt", "text/plain", "not a pdf".getBytes());
    assertThrows(
        com.interviewiq.exception.BadRequestException.class,
        () -> service.upload("a@example.com", file));
    verifyNoInteractions(resumes, users);
  }
}
