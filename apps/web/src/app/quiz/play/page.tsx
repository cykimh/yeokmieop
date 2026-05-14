"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { completeSession } from "@/features/quiz/client";
import { useQuizStore } from "@/features/quiz/store";

export default function QuizPlayPage() {
  const router = useRouter();
  const { sessionId, questions, attempts, cursor, answer } = useQuizStore();
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // 세션 없이 접근 시 카테고리 선택으로
  useEffect(() => {
    if (!sessionId || questions.length === 0) router.replace("/quiz");
  }, [sessionId, questions.length, router]);

  // 마지막 문항까지 답했으면 결과 페이지로
  useEffect(() => {
    if (!sessionId) return;
    if (cursor < questions.length) return;

    (async () => {
      setSubmitting(true);
      setError(null);
      try {
        const res = await completeSession(sessionId, attempts);
        sessionStorage.setItem("yeokmieop.lastResult", JSON.stringify(res));
        router.replace("/quiz/result");
      } catch (e) {
        setError(e instanceof Error ? e.message : "제출 실패");
      } finally {
        setSubmitting(false);
      }
    })();
  }, [cursor, sessionId, questions.length, attempts, router]);

  if (!sessionId || questions.length === 0) return null;
  if (cursor >= questions.length) {
    return (
      <main className="mx-auto max-w-md p-8 text-center">
        <p className="text-[--color-muted]">{submitting ? "결과 집계 중…" : ""}</p>
        {error && <p className="mt-4 text-red-400">{error}</p>}
      </main>
    );
  }

  const q = questions[cursor];
  const progress = ((cursor) / questions.length) * 100;

  return (
    <main className="mx-auto max-w-2xl px-6 py-10">
      <div className="flex items-center justify-between text-xs text-[--color-muted]">
        <span>{cursor + 1} / {questions.length}</span>
        <span>난이도 {"★".repeat(q.difficulty)}{"☆".repeat(5 - q.difficulty)}</span>
      </div>
      <div className="mt-2 h-1 w-full overflow-hidden rounded-full bg-[--color-surface-2]">
        <div className="h-full bg-[--color-accent] transition-all" style={{ width: `${progress}%` }} />
      </div>

      <h2 className="mt-8 text-xl font-semibold leading-relaxed">{q.content}</h2>

      <ul className="mt-6 space-y-3">
        {q.options.map((opt, idx) => (
          <li key={idx}>
            <button
              onClick={() => answer(idx)}
              className="w-full rounded-xl border border-white/5 bg-[--color-surface] p-4 text-left transition hover:border-[--color-accent]"
            >
              <span className="mr-2 text-[--color-accent]">{idx + 1}.</span>
              {opt}
            </button>
          </li>
        ))}
      </ul>
    </main>
  );
}
