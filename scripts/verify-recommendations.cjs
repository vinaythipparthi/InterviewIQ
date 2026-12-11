// Browser UI checks with synthetic API responses; no real accounts or AI calls.
const { chromium } = require(
  require("path").join(
    process.env.TEMP,
    "interviewiq-browser/node_modules/playwright",
  ),
);
const assert = require("node:assert/strict");
(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  const page = await browser.newPage({
    viewport: { width: 1440, height: 1000 },
  });
  const errors = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.addInitScript(() =>
    localStorage.setItem("user", JSON.stringify({ token: "ui-fixture" })),
  );
  let state = "reports";
  await page.route("**/api/interviews", (route) => {
    if (state === "error")
      return route.fulfill({
        status: 503,
        json: { error: "Please try again." },
      });
    return route.fulfill({
      json:
        state === "empty"
          ? []
          : [
              {
                id: 1,
                status: "COMPLETED",
                jobRole: "Java Developer",
                technology: "Spring Boot",
                completedAt: "2026-12-11T11:00:00",
              },
            ],
    });
  });
  await page.route("**/api/interviews/1/evaluation", (route) =>
    route.fulfill({
      json: {
        overallScore: 82,
        strengths:
          "Clear explanations of Java fundamentals;Good understanding of encapsulation",
        weaknesses:
          "Use more concrete examples;Explain trade-offs in your design decisions",
        recommendations:
          "Practice explaining interfaces with a real project example;Review dependency injection and write a small Spring Boot service",
      },
    }),
  );
  try {
    await page.goto("http://localhost:8038/recommendations.html");
    await page.locator(".rec-report").waitFor();
    assert.equal(await page.locator(".rec-feedback li").count(), 6);
    await page.screenshot({
      path: require("path").join(
        process.env.TEMP,
        "interviewiq-recommendations.png",
      ),
      fullPage: true,
    });
    await page.locator("#feedbackSearch").fill("Python");
    await page.getByText("No matching interviews").waitFor();
    await page.locator("#feedbackSearch").fill("spring");
    assert.equal(await page.locator(".rec-report").count(), 1);
    await page.setViewportSize({ width: 390, height: 844 });
    assert(
      await page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth,
      ),
    );
    await page.screenshot({
      path: require("path").join(
        process.env.TEMP,
        "interviewiq-recommendations-mobile.png",
      ),
      fullPage: true,
    });
    state = "empty";
    await page.reload();
    await page.getByText("Your practice plan is waiting").waitFor();
    state = "error";
    await page.reload();
    await page.locator("#retryFeedback").waitFor();
    state = "reports";
    await page.locator("#retryFeedback").click();
    await page.locator(".rec-report").waitFor();
    assert.deepEqual(errors, []);
    console.log(
      "PASS populated feedback, search, mobile overflow, empty state, error/retry, zero script exceptions.",
    );
  } finally {
    await browser.close();
  }
})().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
