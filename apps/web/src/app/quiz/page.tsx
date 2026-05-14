"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { listCategories, sampleQuestions, startSession, type Category } from "@/features/quiz/client";
import { useQuizStore } from "@/features/quiz/store";

export default function QuizSelectPage() {
  const router = useRouter();
  const startQuiz = useQuizStore((s) => s.start);
  const [categories, setCategories] = useState<Category[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    listCategories().then(setCategories).catch((e) => setError(e instanceof Error ? e.message : "불러오기 실패"));
  }, []);

  async function onPick(category: Category) {
    setSubmitting(true);
    setError(null);
    try {
      const qs = await sampleQuestions(category.id, 10);
      if (qs.length === 0) {
        setError("이 카테고리에 출제 가능한 문항이 없습니다.");
        return;
      }
      const session = await startSession(category.id, qs.length);
      startQuiz(session.sessionId, qs);
      router.push("/quiz/play");
    } catch (e) {
      setError(e instanceof Error ? e.message : "세션 시작 실패");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="mx-auto max-w-2xl px-6 py-10">
      <h1 className="text-3xl font-bold">카테고리 선택</h1>
      <p className="mt-2 text-sm text-[--color-muted]">10문항 1세션으로 진행됩니다.</p>

      {error && <p className="mt-4 text-sm text-red-400">{error}</p>}

      <ul className="mt-8 space-y-3">
        {categories === null && <p className="text-[--color-muted]">불러오는 중…</p>}
        {categories?.map((c) => (
          <li key={c.id}>
            <button
              disabled={submitting}
              onClick={() => onPick(c)}
              className="w-full rounded-2xl border border-white/5 bg-[--color-surface] p-5 text-left transition hover:border-[--color-accent] disabled:opacity-50"
            >
              <p className="text-xs uppercase tracking-wider text-[--color-muted]">{c.code}</p>
              <p className="mt-1 text-lg font-semibold">{c.name}</p>
            </button>
          </li>
        ))}
      </ul>
    </main>
  );
}
