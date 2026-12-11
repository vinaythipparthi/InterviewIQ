// Run after installing Playwright in %TEMP%/interviewiq-browser.
// Uses installed Chrome and creates an isolated synthetic account and interview.
const { chromium } = require(
  require("path").join(
    process.env.TEMP,
    "interviewiq-browser/node_modules/playwright",
  ),
);
const assert = require("node:assert/strict");

(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  const mobile = process.argv.includes("--mobile");
  const page = await browser.newPage({
    viewport: mobile
      ? { width: 390, height: 844 }
      : { width: 1440, height: 1000 },
    isMobile: mobile,
    hasTouch: mobile,
  });
  page.setDefaultTimeout(15000);
  const errors = [];
  page.on("pageerror", (error) => errors.push(error.message));
  page.on("dialog", (dialog) => dialog.accept());
  if (process.argv.includes("--fixtures")) {
    let firstQuestionRequest = true;
    // Browser-only fixtures isolate UI behavior from Gemini outages. These do not verify AI output.
    await page.route("**/generate-questions", async (route) => {
      if (firstQuestionRequest) {
        firstQuestionRequest = false;
        await route.fulfill({
          status: 503,
          json: {
            error:
              "The AI service is temporarily unavailable. Please try again.",
          },
        });
        return;
      }
      const url = route
        .request()
        .url()
        .replace("/generate-questions", "/questions");
      const response = await page.request.get(url, {
        headers: route.request().headers(),
      });
      const saved = await response.json();
      if (!saved.length) {
        // Keep real ownership/answer persistence checks in the API verifier; UI uses synthetic questions.
        await route.fulfill({
          json: [1, 2, 3].map((id) => ({
            id,
            text: `Explain Java concept ${id}.`,
          })),
        });
      } else await route.fulfill({ json: saved });
    });
    await page.route("**/api/questions/*/answers", (route) =>
      route.fulfill({ status: 201, json: {} }),
    );
    await page.route("**/evaluate", (route) =>
      route.fulfill({
        json: {
          overallScore: 75,
          communicationScore: 70,
          fillerWords: 1,
          relevance: "high",
          strengths: "Clear explanation",
          weaknesses: "Needs examples",
          recommendations: "Practice examples",
        },
      }),
    );
    console.log(
      "MODE: browser UI fixtures; AI calls and answer saves are simulated",
    );
  }
  const base = "http://localhost:8038/";
  const email = `browser-${Date.now()}@example.com`;
  const password = require("crypto").randomBytes(16).toString("hex");
  try {
    await page.goto(base);
    await page.waitForURL("**/landing.html");
    await page.locator('.nav-links a[href="signup.html"]').click();
    await page.locator("#name").fill("Browser Verification");
    await page.locator("#email").fill(email);
    await page.locator("#password").fill(password);
    await page.locator("#confirm").fill(password);
    await page.locator("#signupForm button").click();
    await page.waitForURL("**/login.html");
    await page.locator("#email").fill(email);
    await page.locator("#password").fill(password);
    await page.locator("#loginForm button").click();
    await page.waitForURL("**/dashboard.html");
    await page.locator("#dashboardData").waitFor({ state: "visible" });
    console.log("PASS browser signup, login, dashboard");
    await page.goto(base + "profile.html");
    await page.waitForFunction(() =>
      document.querySelector("#email").value.includes("@example.com"),
    );
    await page.locator("#name").fill("Updated Browser Verification");
    await page.locator("#profileForm button").click();
    await page.waitForFunction(
      () => document.querySelector("#notice").textContent === "Profile saved.",
    );
    await page.goto(base + "settings.html");
    await page.waitForFunction(
      () =>
        document.querySelector("#accountName").textContent ===
        "Updated Browser Verification",
    );
    assert.equal(await page.locator("#accountEmail").textContent(), email);
    await page.locator("a.settings-action").click();
    await page.waitForURL("**/profile.html");
    console.log(
      "PASS profile editing, settings account details, edit-profile navigation",
    );
    await page.goto(base + "setup-role.html");
    await page.locator('[data-value="Java Developer"]').click();
    await page.locator(".btn-next").click();
    await page.locator(".experience-card").first().click();
    await page.locator("#technology").selectOption("Java");
    await page.locator(".btn-next").click();
    await page.locator('[data-value="Easy"]').click();
    await page.locator(".btn-next").click();
    await page.locator('[data-value="10 Minutes"]').click();
    await page.locator(".btn-next").click();
    await page.waitForURL("**/live-interview.html");
    if (process.argv.includes("--fixtures")) {
      await page.locator("#retryQuestions").waitFor({ state: "visible" });
      assert(await page.locator(".btn-submit").isDisabled());
      await page.locator("#retryQuestions").click();
      console.log(
        "PASS question outage message, disabled submission, retry recovery",
      );
    }
    await page.waitForFunction(
      () =>
        document.querySelector("#questionText").textContent !==
        "Loading question...",
      null,
      { timeout: 120000 },
    );
    assert(
      !(await page
        .locator("#questionText")
        .innerText()
        .then((text) => text.includes("unavailable"))),
      "Gemini is unavailable; live browser interview cannot continue",
    );
    assert.equal(await page.locator("#qTotal").textContent(), "3");
    for (let index = 0; index < 3; index++) {
      await page
        .locator("#answerInput")
        .fill(
          "Java uses encapsulation to protect object state. Interfaces define contracts and abstract classes share state and implementation. I would use unit tests and check edge cases to verify the behavior.",
        );
      await page.locator(".btn-submit").click();
    }
    await page.waitForURL("**/submitting.html");
    await page.waitForURL("**/result.html", { timeout: 150000 });
    assert(
      await page.evaluate(
        () => JSON.parse(localStorage.getItem("result")).score >= 0,
      ),
    );
    console.log(
      "PASS interview wizard, questions, answer entry, submission, results",
    );
    for (const file of [
      "dashboard.html",
      "my-interviews.html",
      "recommendations.html",
    ]) {
      await page.goto(base + file);
      await page.waitForLoadState("networkidle");
      assert(
        !(await page
          .locator("body")
          .innerText()
          .then((text) => text.includes("Could not load"))),
      );
      console.log("PASS " + file);
    }
    await page.goto(base + "settings.html");
    await page.locator("#signOut").click();
    await page.waitForURL("**/login.html");
    await page.goto(base + "profile.html");
    await page.waitForURL("**/login.html");
    assert.deepEqual(errors, []);
    console.log(
      "PASS sign-out, protected-page redirect, zero browser script exceptions",
    );
    await page.setViewportSize({ width: 390, height: 844 });
    for (const file of ["landing.html", "signup.html", "login.html"]) {
      await page.goto(base + file);
      const dimensions = await page.evaluate(() => ({
        content: document.documentElement.scrollWidth,
        viewport: window.innerWidth,
      }));
      console.log("LAYOUT", file, JSON.stringify(dimensions));
    }
  } finally {
    await browser.close();
  }
})().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
