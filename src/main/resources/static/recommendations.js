/** Loads saved feedback and renders searchable interview practice cards. */
(() => {
  const panel = document.getElementById("recommendations");
  const search = document.getElementById("feedbackSearch");
  const count = document.getElementById("feedbackCount");
  const token = JSON.parse(localStorage.getItem("user") || "{}").token;
  let reports = [];
  if (!token) {
    location.replace("login.html");
    return;
  }
  document
    .getElementById("logout")
    .addEventListener("click", () => localStorage.removeItem("user"));
  search.addEventListener("input", renderReports);

  /** Escapes API-provided text before inserting it into HTML. */
  function escapeHtml(value) {
    return String(value ?? "").replace(
      /[&<>"']/g,
      (character) =>
        ({
          "&": "&amp;",
          "<": "&lt;",
          ">": "&gt;",
          '"': "&quot;",
          "'": "&#39;",
        })[character],
    );
  }

  /** Retrieves a protected resource and preserves readable API errors. */
  async function get(path) {
    const response = await fetch(path, {
      headers: { Authorization: `Bearer ${token}` },
    });
    const data = await response.json();
    if (!response.ok)
      throw new Error(data.error || "Could not load your feedback.");
    return data;
  }

  /** Splits stored feedback into individual readable suggestions. */
  function feedbackList(text, emptyMessage) {
    const entries = String(text || "")
      .split(/;\s*|\n+/)
      .map((item) => item.trim())
      .filter(Boolean);
    if (!entries.length) return `<p class="rec-no-detail">${emptyMessage}</p>`;
    return `<ul>${entries.map((item) => `<li>${escapeHtml(item)}</li>`).join("")}</ul>`;
  }

  /** Creates one feedback card with interview context, score, and practical advice. */
  function reportCard({ interview, evaluation }) {
    const date = new Date(interview.completedAt || interview.createdAt);
    const dateLabel = Number.isNaN(date.getTime())
      ? "Date unavailable"
      : date.toLocaleDateString(undefined, {
          day: "numeric",
          month: "short",
          year: "numeric",
        });
    return `<article class="rec-report">
      <header class="rec-report-header">
        <div class="rec-report-title"><span class="rec-role-icon" aria-hidden="true">◇</span><div><h3>${escapeHtml(interview.jobRole)}</h3><p>${escapeHtml(dateLabel)} · ${escapeHtml(interview.technology || "General practice")}</p></div></div>
        <div class="rec-score"><span>Interview score</span><strong>${escapeHtml(evaluation.overallScore ?? "—")}<small> / 100</small></strong></div>
      </header>
      <div class="rec-feedback-grid">
        <section class="rec-feedback rec-strengths"><div class="rec-group-heading"><span aria-hidden="true">✓</span><h4>Keep doing this</h4></div><p class="rec-group-caption">Strengths to build on</p>${feedbackList(evaluation.strengths, "No strengths recorded for this interview.")}</section>
        <section class="rec-feedback rec-improve"><div class="rec-group-heading"><span aria-hidden="true">↗</span><h4>Focus next</h4></div><p class="rec-group-caption">Opportunities to improve</p>${feedbackList(evaluation.weaknesses, "No areas to improve recorded.")}</section>
        <section class="rec-feedback rec-practice"><div class="rec-group-heading"><span aria-hidden="true">✦</span><h4>Put it into practice</h4></div><p class="rec-group-caption">Your next steps</p>${feedbackList(evaluation.recommendations, "Try another interview for more practice suggestions.")}</section>
      </div>
      <footer class="rec-report-footer"><span>Choose one suggestion for your next session.</span><a href="setup-role.html">Start a practice session →</a></footer>
    </article>`;
  }

  /** Filters reports by role or skill and updates the visible result count. */
  function renderReports() {
    const query = search.value.trim().toLowerCase();
    const visible = reports.filter(({ interview }) =>
      `${interview.jobRole} ${interview.technology}`
        .toLowerCase()
        .includes(query),
    );
    count.textContent = `${visible.length} ${visible.length === 1 ? "interview" : "interviews"} with feedback`;
    panel.innerHTML = visible.length
      ? visible.map(reportCard).join("")
      : '<div class="account-card rec-state"><h3>No matching interviews</h3><p>Try a different role or skill.</p></div>';
  }

  /** Loads saved reports and displays distinct loading, empty, success, and failure states. */
  async function loadReports() {
    panel.setAttribute("aria-busy", "true");
    try {
      const interviews = await get("/api/interviews");
      const completed = interviews.filter(
        (interview) => interview.status === "COMPLETED",
      );
      const results = await Promise.allSettled(
        completed.map(async (interview) => ({
          interview,
          evaluation: await get(`/api/interviews/${interview.id}/evaluation`),
        })),
      );
      reports = results
        .filter((result) => result.status === "fulfilled")
        .map((result) => result.value);
      reports.sort(
        (first, second) =>
          new Date(second.interview.completedAt || second.interview.createdAt) -
          new Date(first.interview.completedAt || first.interview.createdAt),
      );
      if (!reports.length) {
        if (completed.length)
          throw new Error(
            "Your feedback could not be loaded. Please try again.",
          );
        count.textContent = "Your next interview starts here";
        panel.innerHTML =
          '<div class="account-card rec-state"><span class="rec-state-icon" aria-hidden="true">✦</span><h3>Your practice plan is waiting</h3><p>Complete an interview to discover your strengths and get personalized next steps.</p><a class="btn-start rec-primary" href="setup-role.html">Start your first interview →</a></div>';
        return;
      }
      search.disabled = false;
      renderReports();
      if (results.some((result) => result.status === "rejected"))
        count.textContent += " · Some reports could not be loaded";
    } catch (error) {
      count.textContent = "Feedback unavailable";
      panel.innerHTML = `<div class="account-card rec-state"><h3>Could not load recommendations</h3><p>${escapeHtml(error.message)}</p><button class="btn-start" id="retryFeedback" type="button">Try again</button></div>`;
      document
        .getElementById("retryFeedback")
        .addEventListener("click", loadReports);
    } finally {
      panel.setAttribute("aria-busy", "false");
    }
  }
  loadReports();
})();
