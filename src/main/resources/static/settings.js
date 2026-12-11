/** Loads the current account details and handles sign-out on the settings page. */
(() => {
  const session = JSON.parse(localStorage.getItem("user") || "{}");
  const notice = document.getElementById("settingsNotice");

  if (!session.token) {
    window.location.replace("login.html");
    return;
  }

  /** Removes the local access token and returns the user to the sign-in page. */
  function signOut(event) {
    event.preventDefault();
    localStorage.removeItem("user");
    window.location.href = "login.html";
  }

  /** Requests the signed-in user's profile and fills in the account details. */
  async function loadAccount() {
    try {
      const response = await fetch("/api/users/me", {
        headers: { Authorization: `Bearer ${session.token}` },
      });
      const profile = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(
          profile.error || "Could not load your account details.",
        );
      }

      document.getElementById("accountName").textContent =
        profile.name || "Not set";
      document.getElementById("accountEmail").textContent = profile.email;
      document.getElementById("accountRole").textContent = profile.role
        ? profile.role
            .toLowerCase()
            .replace(/^\w/, (letter) => letter.toUpperCase())
        : "Candidate";
      session.name = profile.name;
      session.email = profile.email;
      localStorage.setItem("user", JSON.stringify(session));
    } catch (error) {
      notice.textContent = error.message;
      document.getElementById("accountName").textContent = "Unavailable";
      document.getElementById("accountEmail").textContent = "Unavailable";
      document.getElementById("accountRole").textContent = "Unavailable";
    }
  }

  document.getElementById("signOut").addEventListener("click", signOut);
  document.getElementById("logout").addEventListener("click", signOut);
  loadAccount();
})();
