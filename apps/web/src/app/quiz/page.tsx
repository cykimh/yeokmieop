"use client";

import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import {
  listCategories,
  sampleQuestions,
  startSession,
  ERAS,
  ERA_LABEL,
  COUNTRY_LABEL,
  type Category,
  type Era,
} from "@/features/quiz/client";
import { useQuizStore } from "@/features/quiz/store";

export default function QuizSelectPage() {
  const router = useRouter();
  const startQuiz = useQuizStore((s) => s.start);
  const [categories, setCategories] = useState<Category[] | null>(null);
  const [activeEra, setActiveEra] = useState<Era>("ANCIENT");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    listCategories()
      .then((rows) => {
        setCategories(rows);
        // 데이터가 있는 첫 시대로 기본 선택
        const firstWithData = ERAS.find((e) => rows.some((c) => c.era === e));
        if (firstWithData) setActiveEra(firstWithData);
      })
      .catch((e) => setError(e instanceof Error ? e.message : "불러오기 실패"));
  }, []);

  const byEra = useMemo(() => {
    const map: Record<Era, Category[]> = {
      ANCIENT: [], MEDIEVAL: [], EARLY_MODERN: [], MODERN: [], CONTEMPORARY: [],
    };
    (categories ?? []).forEach((c) => {
      if ((ERAS as readonly string[]).includes(c.era)) map[c.era as Era].push(c);
    });
    return map;
  }, [categories]);

  const visibleCountries = byEra[activeEra] ?? [];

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
      <h1 className="text-3xl font-bold">시대를 골라 떠나세요</h1>
      <p className="mt-2 text-sm text-[--color-muted]">10문항 1세션 · 시대 × 국가로 도전</p>

      {error && <p className="mt-4 text-sm text-red-400">{error}</p>}

      <nav aria-label="era-tabs" className="mt-8 flex flex-wrap gap-2 border-b border-white/5 pb-3">
        {ERAS.map((era) => {
          const count = byEra[era].length;
          const active = era === activeEra;
          return (
            <button
              key={era}
              onClick={() => setActiveEra(era)}
              disabled={count === 0}
              data-testid={`era-tab-${era}`}
              className={[
                "rounded-full px-4 py-1.5 text-sm transition",
                active
                  ? "bg-[--color-accent] text-[--color-bg]"
                  : "border border-white/10 text-[--color-muted] hover:text-white",
                count === 0 ? "cursor-not-allowed opacity-30" : "",
              ].join(" ")}
            >
              {ERA_LABEL[era]}
            </button>
          );
        })}
      </nav>

      <section className="mt-6">
        {categories === null && <p className="text-[--color-muted]">불러오는 중…</p>}
        {categories !== null && visibleCountries.length === 0 && (
          <p className="text-sm text-[--color-muted]">이 시대에는 아직 콘텐츠가 없습니다.</p>
        )}
        <ul className="flex flex-wrap gap-3">
          {visibleCountries.map((c) => (
            <li key={c.id}>
              <button
                disabled={submitting}
                onClick={() => onPick(c)}
                data-testid={`country-chip-${c.country}`}
                className="rounded-full border border-white/10 bg-[--color-surface] px-5 py-3 text-left transition hover:border-[--color-accent] disabled:opacity-50"
              >
                <p className="text-xs uppercase tracking-wider text-[--color-muted]">
                  {COUNTRY_LABEL[c.country] ?? c.country}
                </p>
                <p className="mt-0.5 text-base font-semibold">{c.name}</p>
              </button>
            </li>
          ))}
        </ul>
        <p className="mt-6 text-xs text-[--color-muted]">
          ※ 한국 외 시대·국가는 콘텐츠 준비 중입니다.
        </p>
      </section>
    </main>
  );
}
