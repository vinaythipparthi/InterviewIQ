// Shared helpers for requests made to the same-origin Spring Boot API.
const API_BASE = "";

const DURATION_TO_COUNT = {
  "10 Minutes": 3,
  "20 Minutes": 5,
  "30 Minutes": 7,
};

/** Builds request headers and adds the signed-in user's bearer token when present. */
function authHeaders(json = false) {
  const user = JSON.parse(localStorage.getItem("user") || "{}");
  const headers = {};

  if (json) headers["Content-Type"] = "application/json";
  if (user.token) headers.Authorization = `Bearer ${user.token}`;
  return headers;
}

/** Sends a request, parses its JSON response, and turns API errors into readable messages. */
async function requestJson(path, options, fallbackMessage, timeoutMs = 30000) {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), timeoutMs);
  let response;
  let data = {};

  try {
    response = await fetch(API_BASE + path, {
      ...options,
      signal: controller.signal,
    });
    const body = await response.text();
    if (body) {
      try {
        data = JSON.parse(body);
      } catch (_) {
        throw new Error(
          "The server returned an invalid response. Please try again.",
        );
      }
    }
  } catch (error) {
    if (error.name === "AbortError") {
      throw new Error(
        `The request timed out after ${Math.round(timeoutMs / 1000)} seconds. Please try again.`,
      );
    }
    throw error;
  } finally {
    clearTimeout(timeout);
  }

  if (!response.ok) {
    const message =
      data.error ||
      data.message ||
      `${fallbackMessage} (HTTP ${response.status})`;
    throw new Error(message);
  }

  return data;
}

/** Requests questions for the current interview and limits their count by the selected duration. */
async function generateInterview(setup) {
  const interviewId = localStorage.getItem("interviewId");
  if (!interviewId)
    throw new Error("No interview is selected. Start a new interview first.");

  const rows = await requestJson(
    `/api/interviews/${interviewId}/generate-questions`,
    { method: "POST", headers: authHeaders() },
    "Could not load interview questions",
    120000,
  );

  const questions = [];
  for (const row of rows) {
    questions.push({ id: row.id, question: row.text });
  }

  const limit = DURATION_TO_COUNT[setup.duration];
  return limit ? questions.slice(0, limit) : questions;
}

/** Saves each answer through the endpoint that checks question ownership. */
async function submitAnswersToBackend(answers) {
  await Promise.all(
    answers.map((answer) =>
      requestJson(
        `/api/questions/${answer.questionId}/answers`,
        {
          method: "POST",
          headers: authHeaders(true),
          body: JSON.stringify({ answerText: answer.answer }),
        },
        "Could not save the answer",
      ),
    ),
  );
}

/** Saves all answers, requests evaluation, and returns the result-page data shape. */
async function submitInterview(answers, onProgress = () => {}) {
  const interviewId = localStorage.getItem("interviewId");
  const user = JSON.parse(localStorage.getItem("user") || "{}");
  if (!interviewId)
    throw new Error("No interview is selected. Start a new interview first.");
  if (!user.token)
    throw new Error("Please sign in again before submitting your answers.");

  // A timed-out request may already have completed on the server. Recover the saved report.
  const interview = await requestJson(
    `/api/interviews/${interviewId}`,
    { headers: authHeaders() },
    "Could not check interview status",
  );
  let data;
  if (interview.status === "COMPLETED") {
    onProgress("Loading your saved evaluation...");
    data = await requestJson(
      `/api/interviews/${interviewId}/evaluation`,
      { headers: authHeaders() },
      "Could not load the saved evaluation",
    );
  } else {
    onProgress("Saving your answers...");
    await submitAnswersToBackend(answers);
    onProgress(
      "Analyzing all your answers together. This can take up to two minutes...",
    );
    data = await requestJson(
      `/api/interviews/${interviewId}/evaluate`,
      { method: "POST", headers: authHeaders() },
      "Could not evaluate the interview",
      120000,
    );
  }

  return {
    score: data.overallScore,
    strengths: data.strengths ? data.strengths.split("; ") : [],
    weaknesses: data.weaknesses ? data.weaknesses.split("; ") : [],
    suggestions: data.recommendations ? data.recommendations.split("; ") : [],
    fillerWords: data.fillerWords ?? 0,
    confidence: data.confidence ?? data.communicationScore ?? 0,
    relevance: data.relevance || "low",
    answeredCount: answers.length,
  };
}
