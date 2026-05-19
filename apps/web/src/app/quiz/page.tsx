"use client";

import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { ArrowLeft, Shuffle } from "lucide-react";
import {
  listCategories,
  sampleAcross,
  startSession,
  ERAS,
  ERA_LABEL,
  type Category,
  type Era,
} from "@/features/quiz/client";
import { useQuizStore } from "@/features/quiz/store";
import { RequireAuth } from "@/features/auth/RequireAuth";
import { Button, buttonVariants } from "@/components/ui/button";
import { badgeVariants } from "@/components/ui/badge";
import { cn } from "@/lib/utils";

export default function QuizSelectPage() {
  const router = useRouter();
  const startQuiz = useQuizStore((s) => s.start);
  const [categories, setCategories] = useState<Category[] | null>(null);
  const [selected, setSelected] = useState<Set<Era>>(new Set());
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    listCategories()
      .then(setCategories)
      .catch((e) => setError(e instanceof Error ? e.message : "불러오기 실패"));
  }, []);

  const byEra = useMemo(() => {
    const map = new Map<Era, Category[]>();
    (categories ?? []).forEach((c) => {
      if ((ERAS as readonly string[]).includes(c.era)) {
        const arr = map.get(c.era as Era) ?? [];
        arr.push(c);
        map.set(c.era as Era, arr);
      }
    });
    return map;
  }, [categories]);

  function toggle(era: Era) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(era)) next.delete(era);
      else next.add(era);
      return next;
    });
  }

  async function begin(categoryIds: number[], all: boolean) {
    setSubmitting(true);
    setError(null);
    try {
      const qs = await sampleAcross(categoryIds, 10, all);
      if (qs.length === 0) {
        setError("출제 가능한 문항이 없습니다.");
        return;
      }
      const representative = qs[0].categoryId;
      const session = await startSession(representative, qs.length);
      startQuiz(session.sessionId, qs);
      router.push("/quiz/play");
    } catch (e) {
      setError(e instanceof Error ? e.message : "세션 시작 실패");
    } finally {
      setSubmitting(false);
    }
  }

  function onStartSelected() {
    const ids = (categories ?? [])
      .filter((c) => selected.has(c.era as Era))
      .map((c) => c.id);
    if (ids.length === 0) {
      setError("시대를 한 개 이상 선택하거나 랜덤 시작을 눌러주세요.");
      return;
    }
    begin(ids, false);
  }

  return (
    <RequireAuth>
    <main className="mx-auto max-w-2xl px-6 py-10">
      <div className="mb-4">
        <Link
          href="/dashboard"
          className={cn(buttonVariants({ variant: "ghost" }), "inline-flex items-center gap-1 text-sm")}
        >
          <ArrowLeft className="h-4 w-4" /> 대시보드
        </Link>
      </div>
      <h1 className="text-3xl font-bold">시대를 골라 떠나세요</h1>
      <p className="mt-2 text-sm text-muted-foreground">
        여러 시대를 함께 선택할 수 있어요 · 10문항 1세션
      </p>

      {error && <p className="mt-4 text-sm text-destructive">{error}</p>}

      <section className="mt-8">
        {categories === null ? (
          <p className="text-muted-foreground">불러오는 중…</p>
        ) : (
          <ul className="flex flex-wrap gap-2.5">
            {ERAS.map((era) => {
              const count = byEra.get(era)?.length ?? 0;
              const on = selected.has(era);
              return (
                <li key={era}>
                  <button
                    onClick={() => toggle(era)}
                    disabled={count === 0 || submitting}
                    data-testid={`era-chip-${era}`}
                    aria-pressed={on}
                    className={cn(
                      badgeVariants({ variant: on ? "selected" : "muted" }),
                      "cursor-pointer py-2 transition",
                      count === 0 ? "cursor-not-allowed opacity-30" : "",
                      "disabled:pointer-events-none"
                    )}
                  >
                    {ERA_LABEL[era]}
                  </button>
                </li>
              );
            })}
          </ul>
        )}
      </section>

      <div className="mt-10 flex flex-col gap-3">
        <Button
          onClick={onStartSelected}
          disabled={submitting || selected.size === 0}
          data-testid="start-selected"
          className="w-full rounded-full py-4"
        >
          선택한 {selected.size > 0 ? `${selected.size}개 시대` : ""} 퀴즈 시작 →
        </Button>
        <Button
          onClick={() => begin([], true)}
          disabled={submitting}
          data-testid="start-random"
          variant="outline"
          className="inline-flex w-full items-center justify-center gap-2 rounded-full py-4"
        >
          <Shuffle className="h-4 w-4" /> 자신 있다면, 랜덤 시작
        </Button>
      </div>

      <p className="mt-6 text-xs text-muted-foreground">
        ※ 한국 외 국가 콘텐츠는 준비 중입니다.
      </p>
    </main>
    </RequireAuth>
  );
}
