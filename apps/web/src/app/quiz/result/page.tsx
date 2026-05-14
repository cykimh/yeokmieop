"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { CompleteResponseSchema, type CompleteResponse } from "@/features/quiz/client";
import { useQuizStore } from "@/features/quiz/store";

export default function QuizResultPage() {
  const reset = useQuizStore((s) => s.reset);
  const [result, setResult] = useState<CompleteResponse | null>(null);

  useEffect(() => {
    const raw = sessionStorage.getItem("yeokmieop.lastResult");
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
    return <main className="mx-auto max-w-md p-8 text-[--color-muted]">결과를 불러올 수 없습니다.</main>;
  }

  const { session, statsDiff, newBadges } = result;

  return (
    <main className="mx-auto max-w-md px-6 py-10">
      <h1 className="text-3xl font-bold">
        {session.correctCount} / 10 정답
      </h1>
      <p className="mt-2 text-[--color-muted]">+{session.expGained} EXP</p>

      {session.leveledUp && (
        <section className="mt-6 rounded-2xl border border-[--color-accent]/40 bg-[--color-accent]/10 p-5">
          <p className="text-sm uppercase tracking-wider text-[--color-accent]">Level Up</p>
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
          <h2 className="text-sm uppercase tracking-wider text-[--color-muted]">새 뱃지</h2>
          <ul className="mt-2 space-y-2">
            {newBadges.map((b) => (
              <li key={b.code} className="rounded-xl bg-[--color-surface] p-3 text-sm">
                🏆 {b.name}
              </li>
            ))}
          </ul>
        </section>
      )}

      <div className="mt-10 grid grid-cols-2 gap-3">
        <Link href="/dashboard" className="rounded-full border border-white/10 py-3 text-center text-sm">
          대시보드
        </Link>
        <Link href="/quiz" className="rounded-full bg-[--color-accent] py-3 text-center text-sm font-semibold text-[--color-bg]">
          다시 풀기
        </Link>
      </div>
    </main>
  );
}

function Delta({ label, value }: { label: string; value: number }) {
  const sign = value > 0 ? "+" : value < 0 ? "" : "±";
  const color = value > 0 ? "text-green-400" : value < 0 ? "text-red-400" : "text-[--color-muted]";
  return (
    <div className="rounded-xl bg-[--color-surface] p-3">
      <p className="text-xs uppercase text-[--color-muted]">{label}</p>
      <p className={`mt-1 text-lg font-bold ${color}`}>{sign}{value}</p>
    </div>
  );
}
