// Mobile layout checks use synthetic API data; no real AI calls or account changes.
const path = require("path");
const fs = require("fs");
const { chromium } = require(
  path.join(process.env.TEMP, "interviewiq-browser/node_modules/playwright"),
);
const assert = require("node:assert/strict");

(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  const failures = [];
  const output = path.join(process.env.TEMP, "interviewiq-mobile-preview");
  fs.mkdirSync(output, { recursive: true });
  const pages = [
    "landing",
    "login",
    "signup",
    "dashboard",
    "setup-role",
    "experience",
    "difficulty",
    "duration",
    "live-interview",
    "result",
    "profile",
    "settings",
    "my-interviews",
    "recommendations",
    "submitting",
  ];
  for (const width of [320, 390, 768, 1024, 1440]) {
    const page = await browser.newPage({
      viewport: { width, height: width <= 390 ? 844 : 1000 },
      isMobile: width <= 390,
      hasTouch: width <= 768,
    });
    page.on("pageerror", (error) =>
      failures.push(`${width}: ${error.message}`),
    );
    await page.addInitScript(() => {
      localStorage.setItem("user", JSON.stringify({ token: "layout-fixture" }));
      localStorage.setItem("role", "Java Developer");
      localStorage.setItem("experience", "Fresher");
      localStorage.setItem("difficulty", "Easy");
      localStorage.setItem("duration", "10 Minutes");
      localStorage.setItem("interviewId", "1");
      localStorage.setItem(
        "answers",
        JSON.stringify([{ questionId: 1, answer: "Example answer" }]),
      );
      localStorage.setItem(
        "result",
        JSON.stringify({
          score: 82,
          confidence: 75,
          relevance: "high",
          fillerWords: 2,
          strengths: ["Clear explanation"],
          weaknesses: ["Add more examples"],
          suggestions: ["Practice design trade-offs"],
          answeredCount: 1,
        }),
      );
    });
    await page.route("**/api/**", async (route) => {
      const url = new URL(route.request().url()).pathname;
      let data = {};
      if (url === "/api/users/me")
        data = {
          name: "Mobile Candidate",
          email: "candidate@example.com",
          role: "CANDIDATE",
        };
      else if (url === "/api/resumes")
        data = [{ id: 1, fileName: "Candidate_Resume_Java_Developer.pdf" }];
      else if (url === "/api/interviews")
        data = [
          {
            id: 1,
            jobRole: "Java Developer",
            technology: "Spring Boot",
            difficulty: "EASY",
            status: "COMPLETED",
            interviewType: "TECHNICAL",
            score: 82,
            completedAt: "2026-12-11T10:00:00",
          },
        ];
      else if (url.endsWith("/evaluation"))
        data = {
          overallScore: 82,
          strengths: "Clear explanations;Good Java knowledge",
          weaknesses: "Use more examples",
          recommendations:
            "Practice dependency injection;Explain design trade-offs",
        };
      else if (url.endsWith("/generate-questions"))
        data = [
          {
            id: 1,
            text: "Explain how dependency injection helps make a Java application easier to maintain and test.",
          },
        ];
      else if (url === "/api/dashboard")
        data = {
          totalInterviews: 1,
          averageScore: 82,
          bestScore: 82,
          totalPracticeTime: "10m",
          scoreTrend: [{ date: "2026-12-11", score: 82 }],
          weakAreas: [{ name: "Detailed explanations", value: 50 }],
          strengths: [{ name: "Java knowledge", value: 80 }],
          recentInterviews: [
            {
              role: "Java Developer",
              level: "Easy",
              date: "2026-12-11",
              score: 82,
              status: "COMPLETED",
            },
          ],
        };
      else if (url === "/api/interviews/1")
        data = { id: 1, status: "IN_PROGRESS" };
      else if (url.endsWith("/evaluate")) {
        await new Promise((resolve) => setTimeout(resolve, 3000));
        data = { overallScore: 82 };
      }
      await route.fulfill({ json: data }).catch(() => {});
    });
    for (const name of pages) {
      await page.goto(`http://localhost:8038/${name}.html`, {
        waitUntil: "load",
      });
      await page.waitForTimeout(200);
      const layout = await page.evaluate(() => ({
        viewport: innerWidth,
        content: document.documentElement.scrollWidth,
      }));
      if (layout.content > layout.viewport + 1) {
        const overflowing = await page
          .locator("body *")
          .evaluateAll((elements) =>
            elements
              .filter((element) => {
                const box = element.getBoundingClientRect();
                return (
                  box.right > innerWidth + 1 &&
                  getComputedStyle(element).position !== "absolute"
                );
              })
              .slice(0, 8)
              .map((element) => element.className || element.tagName),
          );
        failures.push(
          `${width} ${name}: ${JSON.stringify(layout)} ${overflowing.join(",")}`,
        );
      }
      if (
        width === 390 &&
        [
          "landing",
          "dashboard",
          "live-interview",
          "result",
          "recommendations",
        ].includes(name)
      )
        await page.screenshot({
          path: path.join(output, `${name}.png`),
          fullPage: true,
        });
    }
    await page.close();
    console.log(`Checked ${pages.length} pages at ${width}px`);
  }
  await browser.close();
  console.log("Screenshots:", output);
  console.log("Failures:", JSON.stringify(failures, null, 2));
  assert.deepEqual(failures, []);
})().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
