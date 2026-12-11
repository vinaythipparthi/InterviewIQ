/** Initializes interview history: checks the session, fetches owned interviews, and renders the list or an error state. */
(() => {
  const panel = document.getElementById("interviews");
  const token = JSON.parse(localStorage.getItem("user") || "{}").token;
  document
    .getElementById("logout")
    .addEventListener(
      "click",
      /* Handles the browser event. */ () => localStorage.removeItem("user"),
    );
  if (!token) {
    location.replace("login.html");
    return;
  }
  /** Escapes API-provided text before it is inserted into interview history markup. */
  const esc = (value) =>
    String(value ?? "").replace(
      /[&<>"']/g,
      /* Escapes one matched character before it is inserted into HTML. */ (
        ch,
      ) =>
        ({
          "&": "&amp;",
          "<": "&lt;",
          ">": "&gt;",
          '"': "&quot;",
          "'": "&#39;",
        })[ch],
    );
  fetch("/api/interviews", { headers: { Authorization: `Bearer ${token}` } })
    .then(
      /* Handles the successful response. */ async (response) => {
        const data = await response.json();
        if (!response.ok)
          throw new Error(data.error || "Could not load interviews");
        return data;
      },
    )
    .then(
      /* Handles the successful response. */ (items) => {
        if (!items.length) {
          panel.innerHTML =
            '<div class="account-empty"><h2>No interviews yet</h2><p>Start a mock interview and it will appear here.</p><a class="btn-start" href="setup-role.html">Start Interview</a></div>';
          return;
        }
        panel.innerHTML = items
          .map(
            /* Maps one item to an output value. */ (item) =>
              `<article class="account-row"><div><strong>${esc(item.jobRole)}</strong><span class="account-muted">${esc(item.technology)} · ${esc(item.interviewType)}</span></div><div><span class="account-badge">${esc(item.status)}</span></div><div><span class="account-muted">${esc(item.difficulty)} · ${esc(item.duration ?? "—")} min</span></div><div><strong>${item.score == null ? "—" : `${esc(item.score)} / 100`}</strong><span class="account-muted">${item.completedAt ? new Date(item.completedAt).toLocaleDateString() : "In progress"}</span></div></article>`,
          )
          .join("");
      },
    )
    .catch(
      /* Handles the request error and shows it on the page. */ (error) => {
        panel.innerHTML = `<div class="account-empty"><h2>Could not load interviews</h2><p>${esc(error.message)}</p></div>`;
      },
    );
})();
