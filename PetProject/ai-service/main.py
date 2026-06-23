from __future__ import annotations

import json
import os
import re
from typing import List

import httpx
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field


class LessonQuizRequest(BaseModel):
    lessonText: str = Field(min_length=1)


class QuizQuestion(BaseModel):
    question: str
    options: List[str]
    answer: str


class QuizResponse(BaseModel):
    questions: List[QuizQuestion]
    source: str


app = FastAPI(title="AI Lesson Quiz Generator API")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:3000", "http://localhost:5173"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


def _keywords(lesson_text: str) -> List[str]:
    words = []
    seen = set()
    for token in re.split(r"\W+", lesson_text.lower()):
        if len(token) >= 5 and token not in seen:
            words.append(token)
            seen.add(token)
        if len(words) == 4:
            break
    return words or ["lesson", "topic", "concept"]


def _fallback(lesson_text: str) -> QuizResponse:
    cleaned = lesson_text.strip()
    words = _keywords(cleaned)
    questions = [
        QuizQuestion(
            question="What is the main idea of this lesson?",
            options=[words[0], "A sports update", "A shopping list", "A random fact"],
            answer=words[0],
        ),
        QuizQuestion(
            question="Which keyword best captures the lesson?",
            options=[words[0], words[min(1, len(words) - 1)], words[min(2, len(words) - 1)], "summary"],
            answer=words[0],
        ),
        QuizQuestion(
            question="What should a learner remember most?",
            options=[f"The lesson emphasizes {words[0]}", "The lesson is about music", "Nothing important", "Only dates and numbers"],
            answer=f"The lesson emphasizes {words[0]}",
        ),
        QuizQuestion(
            question="How would you summarize the lesson in one short sentence?",
            options=[f"It is about {words[0]}", "It is about travel plans", "It is about cooking", "It is about games"],
            answer=f"It is about {words[0]}",
        ),
        QuizQuestion(
            question="Which statement is most likely true based on the lesson?",
            options=[f"The lesson includes the topic: {words[0]}.", "The lesson has no topic.", "The lesson is unrelated to learning.", "The lesson is only a title."],
            answer=f"The lesson includes the topic: {words[0]}.",
        ),
    ]
    return QuizResponse(questions=questions, source="fallback")


async def _ollama_response(lesson_text: str) -> QuizResponse | None:
    ollama_base_url = os.getenv("OLLAMA_BASE_URL", "http://localhost:11434").rstrip("/")
    ollama_model = os.getenv("OLLAMA_MODEL", "llama3")
    prompt = f"""
You generate 5 quiz questions from the lesson text.
Return valid JSON only with this shape:
{{
  "questions": [
    {{"question": "...", "options": ["...", "...", "...", "..."], "answer": "..."}}
  ]
}}
Lesson text:
{lesson_text}
""".strip()

    async with httpx.AsyncClient(timeout=45) as client:
        response = await client.post(
            f"{ollama_base_url}/api/generate",
            json={"model": ollama_model, "prompt": prompt, "stream": False, "format": "json"},
        )
        response.raise_for_status()
        payload = response.json()
        raw = payload.get("response") or payload.get("message", {}).get("content") or ""
        raw = raw.strip()
        if not raw:
            return None
        try:
            parsed = json.loads(raw)
        except json.JSONDecodeError:
            match = re.search(r"\{.*\}", raw, flags=re.DOTALL)
            if not match:
                return None
            parsed = json.loads(match.group(0))

    questions = []
    for item in parsed.get("questions", [])[:5]:
        question = str(item.get("question", "")).strip()
        options = [str(option).strip() for option in item.get("options", []) if str(option).strip()]
        answer = str(item.get("answer", "")).strip()
        if question and options and answer:
            questions.append(QuizQuestion(question=question, options=options, answer=answer))

    if len(questions) != 5:
        return None

    return QuizResponse(questions=questions, source="ollama")


@app.get("/health")
async def health() -> dict[str, str]:
    return {"status": "ok"}


@app.post("/generate", response_model=QuizResponse)
async def generate(request: LessonQuizRequest) -> QuizResponse:
    ollama_response = await _ollama_response(request.lessonText)
    return ollama_response or _fallback(request.lessonText)

