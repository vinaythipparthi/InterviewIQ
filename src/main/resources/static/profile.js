/** Loads profile data and provides profile editing and resume upload controls. */
(() => {
  const session = JSON.parse(localStorage.getItem("user") || "{}");
  const token = session.token;
  const profileNotice = document.getElementById("notice");
  const resumeNotice = document.getElementById("resumeNotice");
  const resumeList = document.getElementById("resumeList");

  if (!token) {
    location.replace("login.html");
    return;
  }

  document.getElementById("logout").addEventListener(
    "click",
    /* Clears the signed-in session. */ () => {
      localStorage.removeItem("user");
    },
  );
  document
    .getElementById("profileForm")
    .addEventListener("submit", saveProfile);
  document
    .getElementById("resumeForm")
    .addEventListener("submit", uploadResume);
  resumeList.addEventListener("click", handleResumeListClick);

  /** Sends an authenticated API request and turns server errors into readable messages. */
  async function request(path, options = {}) {
    const headers = {
      Authorization: `Bearer ${token}`,
      ...(options.headers || {}),
    };
    if (options.body && !(options.body instanceof FormData)) {
      headers["Content-Type"] = "application/json";
    }

    const response = await fetch(path, { ...options, headers });
    const data = await response.json().catch(() => ({}));
    if (!response.ok)
      throw new Error(
        data.error ||
          data.message ||
          `Request failed (HTTP ${response.status})`,
      );
    return data;
  }

  /** Loads the account's profile fields into the form. */
  async function loadProfile() {
    try {
      const user = await request("/api/users/me");
      document.getElementById("name").value = user.name;
      document.getElementById("email").value = user.email;
      document.getElementById("role").value = user.role;
    } catch (error) {
      profileNotice.textContent = error.message;
    }
  }

  /** Saves the changed display name and updates the browser's saved session. */
  async function saveProfile(event) {
    event.preventDefault();
    profileNotice.textContent = "Saving...";

    try {
      const user = await request("/api/users/me", {
        method: "PUT",
        body: JSON.stringify({ name: document.getElementById("name").value }),
      });
      session.name = user.name;
      localStorage.setItem("user", JSON.stringify(session));
      profileNotice.textContent = "Profile saved.";
    } catch (error) {
      profileNotice.textContent = error.message;
    }
  }

  /** Loads the resumes owned by the signed-in account. */
  async function loadResumes() {
    resumeNotice.textContent = "Loading resumes...";
    try {
      renderResumes(await request("/api/resumes"));
      resumeNotice.textContent = "";
    } catch (error) {
      resumeNotice.textContent = error.message;
    }
  }

  /** Builds the resume list using text nodes so filenames are never treated as HTML. */
  function renderResumes(resumes) {
    resumeList.replaceChildren();
    if (!resumes.length) {
      resumeList.textContent = "No resumes uploaded yet.";
      return;
    }

    const selectedId = localStorage.getItem("resumeId");
    for (const resume of resumes) {
      const row = document.createElement("div");
      row.className = "account-row";

      const fileName = document.createElement("strong");
      fileName.textContent = resume.fileName;
      row.append(fileName);

      const selectButton = document.createElement("button");
      selectButton.type = "button";
      selectButton.className = "btn-start";
      selectButton.dataset.action = "select-resume";
      selectButton.dataset.resumeId = resume.id;
      selectButton.textContent =
        String(resume.id) === selectedId ? "Selected" : "Use for interviews";
      row.append(selectButton);
      resumeList.append(row);
    }
  }

  /** Uploads a PDF to the resume endpoint and refreshes the list after analysis succeeds. */
  async function uploadResume(event) {
    event.preventDefault();
    const file = document.getElementById("resumeFile").files[0];
    if (!file) return;

    const form = new FormData();
    form.append("file", file);
    resumeNotice.textContent = "Uploading and analyzing resume...";
    try {
      const resume = await request("/api/resumes/upload", {
        method: "POST",
        body: form,
      });
      localStorage.setItem("resumeId", resume.id);
      event.target.reset();
      await loadResumes();
      const analysisAvailable =
        resume.extractedSkills && resume.extractedSkills !== "{}";
      resumeNotice.textContent = analysisAvailable
        ? "Resume analyzed and selected for your next interview."
        : "Resume uploaded and selected. AI skill analysis is temporarily unavailable; the extracted resume text is still ready to personalize your interview.";
    } catch (error) {
      resumeNotice.textContent = error.message;
    }
  }

  /** Selects a resume for the next interview or clears the selection when clicked again. */
  function handleResumeListClick(event) {
    const button = event.target.closest('[data-action="select-resume"]');
    if (!button) return;

    if (localStorage.getItem("resumeId") === button.dataset.resumeId) {
      localStorage.removeItem("resumeId");
      resumeNotice.textContent = "Resume selection cleared.";
    } else {
      localStorage.setItem("resumeId", button.dataset.resumeId);
      resumeNotice.textContent = "Resume selected for your next interview.";
    }
    loadResumes();
  }

  loadProfile();
  loadResumes();
})();
