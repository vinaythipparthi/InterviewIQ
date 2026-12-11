package com.interviewiq.service;

import com.interviewiq.ai.AiQuestionGenerator;
import com.interviewiq.entity.Interview;
import com.interviewiq.entity.Question;
import com.interviewiq.exception.ResourceNotFoundException;
import com.interviewiq.repository.InterviewRepository;
import com.interviewiq.repository.QuestionRepository;
import com.interviewiq.repository.ResumeRepository;
import com.interviewiq.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/** Loads interview questions and creates them once using the optional resume context. */
@Service
public class QuestionService {
  private static final int MAX_RESUME_CONTEXT = 8_000;

  private final QuestionRepository questions;
  private final InterviewRepository interviews;
  private final UserRepository users;
  private final ResumeRepository resumes;
  private final AiQuestionGenerator generator;

  /** Stores the repositories and AI generator used by question workflows. */
  public QuestionService(
      QuestionRepository questions,
      InterviewRepository interviews,
      UserRepository users,
      ResumeRepository resumes,
      AiQuestionGenerator generator) {
    this.questions = questions;
    this.interviews = interviews;
    this.users = users;
    this.resumes = resumes;
    this.generator = generator;
  }

  /** Confirms ownership, then returns the interview's saved questions. */
  public List<Question> getQuestionsForInterview(String email, Long interviewId) {
    Interview interview = ownedInterview(email, interviewId);
    return questions.findByinterviewId(interview.getId());
  }

  /** Reuses saved questions or generates and stores a new set for this interview. */
  public List<Question> generate(String email, Long interviewId) {
    Interview interview = ownedInterview(email, interviewId);
    List<Question> savedQuestions = questions.findByinterviewId(interviewId);
    if (!savedQuestions.isEmpty()) return savedQuestions;

    String resumeText = loadResumeContext(interview, email);
    String roleContext =
        interview.getRole()
            + ". Experience level: "
            + interview.getExperienceLevel()
            + ". Interview type: "
            + interview.getInterviewType();
    List<AiQuestionGenerator.QuestionDraft> drafts =
        generator.generate(
            roleContext,
            interview.getTechnology(),
            interview.getDifficulty(),
            resumeText,
            interview.getDuration() >= 30 ? 7 : interview.getDuration() >= 20 ? 5 : 3);
    List<Question> generatedQuestions = new ArrayList<>();
    for (int index = 0; index < drafts.size(); index++) {
      AiQuestionGenerator.QuestionDraft draft = drafts.get(index);
      Question question = new Question();
      question.setInterviewId(interviewId);
      question.setQuestionText(draft.question());
      question.setExpectedConcepts(draft.expectedConcepts());
      question.setDifficultyLevel(interview.getDifficulty());
      question.setQuestionOrder(index + 1);
      generatedQuestions.add(question);
    }
    return questions.saveAll(generatedQuestions);
  }

  /** Loads the selected resume text and caps it to keep the AI prompt a sensible size. */
  private String loadResumeContext(Interview interview, String email) {
    if (interview.getResumeId() == null) return "";

    String text =
        resumes
            .findByIdAndUserEmail(interview.getResumeId(), email)
            .map(resume -> resume.getExtractedText())
            .orElse("");
    return text.substring(0, Math.min(text.length(), MAX_RESUME_CONTEXT));
  }

  /** Loads an interview only when it belongs to the supplied email. */
  private Interview ownedInterview(String email, Long interviewId) {
    Long userId =
        users
            .findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"))
            .getId();
    return interviews
        .findByIdAndUserId(interviewId, userId)
        .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
  }
}
