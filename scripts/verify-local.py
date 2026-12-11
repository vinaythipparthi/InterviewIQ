"""Exercise the local app with a separate synthetic account and live Gemini calls.

Run: python scripts/verify-local.py
Creates one test account and interview; does not use or print existing credentials.
"""
import json
import secrets
import time
import urllib.request
import urllib.error
import sys
import os

BASE = os.environ.get("INTERVIEWIQ_BASE_URL", "http://localhost:8038").rstrip("/")
token = None


def request(path, body=None, method=None):
    """Call the app with a bounded wait and report only endpoint, timing, and status."""
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    data = None if body is None else json.dumps(body).encode()
    started = time.monotonic()
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            result = json.load(response)
            print(f"PASS {req.get_method()} {path}: {response.status}, {time.monotonic()-started:.1f}s", flush=True)
            return result
    except urllib.error.HTTPError as error:
        print(f"FAIL {req.get_method()} {path}: HTTP {error.code}", flush=True)
        raise RuntimeError(error.read().decode()) from None


def main():
    """Verify auth, AI questions, answer retry, evaluation, persistence, and dashboard."""
    global token
    email = "review-" + secrets.token_hex(6) + "@example.com"
    password = secrets.token_urlsafe(24)
    registered = request("/api/auth/register", {"name": "Verification account", "email": email, "password": password})
    token = registered["token"]
    login = request("/api/auth/login", {"email": email, "password": password})
    token = login["token"]
    assert request("/api/users/me")["email"] == email
    if "--resume-only" in sys.argv:
        verify_resume()
        return
    interview = request("/api/interviews", {"jobRole": "Java Developer", "technology": "Java", "difficulty": "EASY", "interviewType": "TECHNICAL", "experienceLevel": "Fresher", "duration": 10})
    path = "/api/interviews/" + str(interview["id"])
    request(path + "/start", method="POST")
    questions = request(path + "/generate-questions", method="POST")
    assert len(questions) == 3
    assert all(question["text"] for question in questions)
    assert request(path + "/questions") == questions
    for question in questions:
        answer_path = f'/api/questions/{question["id"]}/answers'
        payload = {"answerText": "Java encapsulation protects object state using private fields and public methods. Interfaces define a contract, while abstract classes can share state and implementation. I would select the design based on the required behavior and test edge cases."}
        answer = request(answer_path, payload)
        retried = request(answer_path, payload)
        assert answer["id"] == retried["id"], "Retry duplicated an answer"
    result = request(path + "/evaluate", method="POST")
    assert 0 <= result["overallScore"] <= 100
    saved = request(path + "/evaluation")
    assert saved == result, "Persisted report differs from original evaluation"
    completed = request(path + "/complete", method="POST")
    assert completed["score"] == result["overallScore"]
    assert request(path)["status"] == "COMPLETED"
    request("/api/dashboard")
    feedback = request(path + "/feedback")
    assert isinstance(feedback, dict)
    print("Live interview workflow checks passed.", flush=True)


def verify_resume():
    """Upload a generated text PDF, check analysis, and remove the test resume afterward."""
    text = b"BT /F1 12 Tf 50 750 Td (Synthetic Candidate - Java, Spring Boot, SQL. Computer Science degree.) Tj ET"
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        b"<< /Length " + str(len(text)).encode() + b" >>\nstream\n" + text + b"\nendstream",
    ]
    pdf = b"%PDF-1.4\n"
    offsets = [0]
    for index, obj in enumerate(objects, 1):
        offsets.append(len(pdf))
        pdf += str(index).encode() + b" 0 obj\n" + obj + b"\nendobj\n"
    xref = len(pdf)
    pdf += b"xref\n0 6\n0000000000 65535 f \n"
    for offset in offsets[1:]:
        pdf += f"{offset:010d} 00000 n \n".encode()
    pdf += f"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF".encode()
    boundary = "InterviewIQ" + secrets.token_hex(12)
    body = (f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="synthetic-resume.pdf"\r\nContent-Type: application/pdf\r\n\r\n'.encode()
            + pdf + f"\r\n--{boundary}--\r\n".encode())
    req = urllib.request.Request(BASE + "/api/resumes/upload", data=body, headers={
        "Authorization": "Bearer " + token, "Content-Type": "multipart/form-data; boundary=" + boundary})
    with urllib.request.urlopen(req, timeout=120) as response:
        resume = json.load(response)
    assert "Spring Boot" in resume["extractedText"]
    analysis = json.loads(resume["extractedSkills"])
    assert request("/api/resumes")[0]["id"] == resume["id"]
    print("PASS PDF upload and extraction; live Gemini analysis: " + ("PASS" if "skills" in analysis else "UNAVAILABLE (fallback saved)"), flush=True)
    delete = urllib.request.Request(BASE + "/api/resumes/" + str(resume["id"]),
        headers={"Authorization": "Bearer " + token}, method="DELETE")
    with urllib.request.urlopen(delete, timeout=15) as response:
        assert response.status == 204


if __name__ == "__main__":
    main()
