"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { CompleteResponseSchema, type CompleteResponse } from "@/features/quiz/client";
import { AttemptReview } from "@/features/quiz/AttemptReview";
import { useQuizStore } from "@/features/quiz/store";
import { RequireAuth } from "@/features/auth/RequireAuth";
import { Card } from "@/components/ui/card";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export default function QuizResultPage() {
  const reset = useQuizStore((s) => s.reset);
  const [result, setResult] = useState<CompleteResponse | null>(null);
  const [sessionId, setSessionId] = useState<string | null>(null);

  useEffect(() => {
    const raw = sessionStorage.getItem("yeokmieop.lastResult");
    setSessionId(sessionStorage.getItem("yeokmieop.lastSessionId"));
    if (!raw) return;
    try {
      const parsed = CompleteResponseSchema.parse(JSON.parse(raw));
      setResult(parsed);
    } catch {
      // ignore
    }
  }, []);

  useEffect(() => {
    return () => { reset(); };
  }, [reset]);

  if (!result) {
    return (
      <RequireAuth>
        <main className="mx-auto max-w-md p-8 text-muted-foreground">결과를 불러올 수 없습니다.</main>
      </RequireAuth>
    );
  }

  const { session, statsDiff, newBadges } = result;

  return (
    <RequireAuth>
    <main className="mx-auto max-w-md px-6 py-10">
      <h1 className="text-3xl font-bold">
        {session.correctCount} / 10 정답
      </h1>
      <p className="mt-2 text-muted-foreground">+{session.expGained} EXP</p>

      {session.leveledUp && (
        <section className="mt-6 rounded-2xl border border-primary/40 bg-primary/10 p-5">
          <p className="text-sm uppercase tracking-wider text-primary">Level Up</p>
          <p className="mt-1 text-2xl font-bold">Lv.{session.newLevel} 달성!</p>
        </section>
      )}

      <section className="mt-6 grid grid-cols-3 gap-3 text-center text-sm">
        <Delta label="STR" value={statsDiff.str} />
        <Delta label="INT" value={statsDiff.intelligence} />
        <Delta label="VIT" value={statsDiff.vit} />
      </section>

      {newBadges.length > 0 && (
        <section className="mt-6">
          <h2 className="text-sm uppercase tracking-wider text-muted-foreground">새 뱃지</h2>
          <ul className="mt-2 space-y-2">
            {newBadges.map((b) => (
              <li key={b.code} className="rounded-xl bg-card p-3 text-sm">
                🏆 {b.name}
              </li>
            ))}
          </ul>
        </section>
      )}

      {sessionId && (
        <section className="mt-8">
          <h2 className="text-sm uppercase tracking-wider text-muted-foreground">풀이 내역</h2>
          <div className="mt-3">
            <AttemptReview sessionId={sessionId} />
          </div>
        </section>
      )}

      <div className="mt-10 grid grid-cols-2 gap-3">
        <Link href="/dashboard" className={cn(buttonVariants({ variant: "outline" }), "rounded-full py-3 text-center text-sm")}>
          대시보드
        </Link>
        <Link href="/quiz" className={cn(buttonVariants({ variant: "default" }), "rounded-full py-3 text-center text-sm font-semibold")}>
          다시 풀기
        </Link>
      </div>
    </main>
    </RequireAuth>
  );
}

function Delta({ label, value }: { label: string; value: number }) {
  const sign = value > 0 ? "+" : value < 0 ? "" : "±";
  const color = value > 0 ? "text-success" : value < 0 ? "text-destructive" : "text-muted-foreground";
  return (
    <Card>
      <p className="text-xs uppercase text-muted-foreground">{label}</p>
      <p className={`mt-1 text-lg font-bold ${color}`}>{sign}{value}</p>
    </Card>
  );
}
