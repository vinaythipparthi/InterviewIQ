"""Generate the architecture SVG embedded in docs/TECH_STACK_AND_AI.md.

Run from the project root: python scripts/draw-architecture.py
The drawing uses only Python's standard library; no external drawing service is needed.
"""
from html import escape
from pathlib import Path

parts = []


def text(x, y, value, size=18, color="#475569", weight="400"):
    """Add escaped SVG text at an explicit position."""
    parts.append(f'<text x="{x}" y="{y}" font-size="{size}" fill="{color}" font-weight="{weight}">{escape(value)}</text>')


def box(x, y, width, height, title, lines, fill="#ffffff", border="#dbe2ee"):
    """Draw a component group and its implementation notes."""
    parts.append(f'<rect x="{x}" y="{y}" width="{width}" height="{height}" rx="14" fill="{fill}" stroke="{border}" stroke-width="2"/>')
    text(x + 22, y + 34, title, 22, "#172554", "700")
    for index, line in enumerate(lines):
        text(x + 22, y + 65 + index * 27, line)


def arrow(points, label=None, label_x=0, label_y=0, color="#64748b"):
    """Draw a directed dependency or data-flow arrow with an optional label."""
    parts.append(f'<polyline points="{points}" fill="none" stroke="{color}" stroke-width="2.5" marker-end="url(#arrow)"/>')
    if label:
        text(label_x, label_y, label, 15, color)


parts.append('<svg xmlns="http://www.w3.org/2000/svg" width="1600" height="1480" viewBox="0 0 1600 1480" role="img" aria-labelledby="title desc">')
parts.append('<title id="title">InterviewIQ complete component architecture</title><desc id="desc">Browser pages call Spring controllers through JWT security. Controllers coordinate services and repositories. Services store data in MySQL, call Gemini through Spring AI, and process PDF files on disk. Responses return along the same request path.</desc>')
parts.append('<defs><marker id="arrow" markerWidth="10" markerHeight="10" refX="8" refY="3" orient="auto"><path d="M0,0 L0,6 L8,3 z" fill="#64748b"/></marker></defs>')
parts.append('<rect width="1600" height="1480" fill="#f5f7fc"/><g font-family="Arial, sans-serif">')
text(50, 55, "InterviewIQ | how the components connect", 32, "#172554", "700")
text(50, 88, "Solid arrows show calls/data flow. Results return to the caller along the same path.", 18)
box(50, 120, 1490, 155, "1  BROWSER — HTML / CSS / JavaScript", [
    "Landing → Signup / Login → Dashboard → Role → Experience & Skill → Difficulty → Duration → Live Interview",
    "Live Interview → Submitting → Results | My Interviews | Recommendations | Profile / Resumes | Settings",
    "Fetch + bearer token • localStorage: session, selections, temporary answers/results • Web Speech API: playback and dictation",
], "#eeebff", "#c4b5fd")
arrow("540,275 540,330", "HTTP requests / JSON or PDF multipart", 565, 309)
box(50, 330, 990, 140, "2  SECURITY & REQUEST HANDLING", [
    "SecurityConfig → JwtAuthenticationFilter → JwtService verifies signature + expiry",
    "CustomUserDetailsService → UserRepository loads account and role; candidate APIs require authentication",
    "Public: static pages, auth endpoints, Swagger | CORS configuration | Jakarta request validation",
], "#eff6ff", "#bfdbfe")
box(1100, 330, 440, 140, "PUBLIC AUTH PATH", ["AuthController → AuthService", "UserRepository + BCrypt", "JwtService → signed access token"], "#eff6ff", "#bfdbfe")
arrow("1040,400 1100,400")
arrow("540,470 540,520", "authenticated email + validated input", 565, 501)
box(50, 520, 990, 140, "3  CONTROLLERS — route requests and return DTOs", [
    "InterviewController • QuestionController • AnswerController • EvaluationController",
    "AuthController • UserController • ResumeController • DashboardController",
    "UserController and EvaluationController also query repositories directly; entities stay inside the backend.",
])
box(1100, 520, 440, 140, "AI FEATURE HELPERS", ["AiQuestionGenerator / AiResumeAnalyzer", "AiAnswerEvaluator / AiFeedbackGenerator", "Build prompts and validate feature JSON"], "#faf5ff", "#ddd6fe")
arrow("540,660 540,725", "delegate workflow", 565, 699)
arrow("1040,590 1100,590")
arrow("70,660 30,660 30,1000 50,1000")
text(65, 690, "Profile / evaluation queries also access repositories directly", 13)
box(50, 725, 990, 175, "4  SERVICES — application rules and ownership checks", [
    "AuthService • InterviewService • QuestionService • AnswerService",
    "EvaluationService: batch scores → averages + feedback → saved summaries",
    "DashboardService: saved statistics | ResumeService: validate PDF → extract → analyze → save",
    "QuestionService adds role, experience, type, skill, difficulty, duration count and optional resume text.",
])
arrow("1040,790 1070,790 1070,610 1100,610", "", 0, 0)
text(900, 704, "AI requests →", 15)
box(1100, 710, 440, 140, "SHARED AI INTEGRATION", ["AIService → ChatClient (AiConfig)", "Spring AI Google GenAI → JSON output", "Model/key from application.properties + .env"], "#faf5ff", "#ddd6fe")
arrow("1320,660 1320,710")
arrow("1320,850 1320,945", "HTTPS prompts / generated JSON", 1120, 907)
box(1100, 945, 440, 110, "GOOGLE GEMINI API", ["Questions • Resume analysis", "Answer evaluation • Additional feedback"], "#f0fdf4", "#bbf7d0")
arrow("540,900 540,945", "repository calls", 565, 929)
box(50, 945, 990, 110, "5  REPOSITORIES → JPA / HIBERNATE → MYSQL CONNECTOR", [
    "UserRepository • ResumeRepository • InterviewRepository",
    "QuestionRepository • AnswerRepository • EvaluationRepository",
])
arrow("540,1055 540,1130", "entity mapping / SQL / saved records", 565, 1103)
box(50, 1130, 990, 130, "6  MYSQL — durable application data", [
    "users → resumes + interviews → questions → answers → evaluations",
    "Interview summaries also link evaluations directly to interviews.",
    "Flyway V1–V5 applies schema changes; Hibernate validates the schema at startup.",
], "#f0fdf4", "#bbf7d0")
arrow("980,900 1070,900 1070,1158 1100,1158", "", 0, 0)
box(1100, 1130, 440, 130, "PDF UTILITIES & FILE STORAGE", ["ResumeParserUtil → PDFBox → text", "FileStorageUtil → uploads/*.pdf on disk", "MySQL keeps path, text and skills JSON"], "#fff7ed", "#fed7aa")
box(50, 1310, 1490, 115, "CROSS-CUTTING BEHAVIOR", [
    "GlobalExceptionHandler → readable JSON errors | UI shows loading, retry, empty and error states | Flyway + configuration at startup",
    "Speech runs in the browser. Gemini receives text, not microphone recordings. Recommendations reads saved evaluations, not new AI output.",
])
parts.append('</g></svg>')
output = Path('docs/images/interviewiq-connections.svg')
output.parent.mkdir(parents=True, exist_ok=True)
output.write_text('\n'.join(parts), encoding='utf-8')
print(output)
