"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { ArrowLeft, Check, X } from "lucide-react";
import { completeSession } from "@/features/quiz/client";
import { useQuizStore } from "@/features/quiz/store";
import { RequireAuth } from "@/features/auth/RequireAuth";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const FEEDBACK_MS = 900;

export default function QuizPlayPage() {
  const router = useRouter();
  const {
    sessionId, questions, cursor, combo,
    select, advance, isLast, buildAttempts, markSubmitted,
  } = useQuizStore();
  const [picked, setPicked] = useState<number | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    if (!sessionId || questions.length === 0) router.replace("/quiz");
  }, [sessionId, questions.length, router]);

  useEffect(() => () => { if (timer.current) clearTimeout(timer.current); }, []);

  if (!sessionId || questions.length === 0) return null;

  const q = questions[cursor];
  const answered = picked !== null;
  const progress = ((cursor + (answered ? 1 : 0)) / questions.length) * 100;

  async function finish() {
    setSubmitting(true);
    try {
      const res = await completeSession(sessionId!, buildAttempts());
      markSubmitted();
      sessionStorage.setItem("yeokmieop.lastResult", JSON.stringify(res));
      sessionStorage.setItem("yeokmieop.lastSessionId", sessionId!);
      router.replace("/quiz/result");
    } catch (e) {
      setError(e instanceof Error ? e.message : "제출 실패");
      setSubmitting(false);
    }
  }

  function onPick(idx: number) {
    if (answered) return;
    const correct = idx === q.answerIdx;
    setPicked(idx);
    select(idx, correct);
    timer.current = setTimeout(() => {
      if (isLast()) {
        finish();
      } else {
        advance();
        setPicked(null);
      }
    }, FEEDBACK_MS);
  }

  const showCombo = answered && combo >= 3;

  return (
    <RequireAuth>
    <main className="relative mx-auto max-w-2xl px-6 py-10">
      <div className="mb-4">
        <Link href="/dashboard" className={cn(buttonVariants({ variant: "ghost" }), "inline-flex items-center gap-1 text-sm")}>
          <ArrowLeft className="h-4 w-4" /> 대시보드
        </Link>
      </div>

      <div className="flex items-center justify-between text-xs text-muted-foreground">
        <span>{cursor + 1} / {questions.length}</span>
        <span>난이도 {"★".repeat(q.difficulty)}{"☆".repeat(5 - q.difficulty)}</span>
      </div>
      <div className="mt-2 h-1 w-full overflow-hidden rounded-full bg-accent">
        <div className="h-full bg-primary transition-all" style={{ width: `${progress}%` }} />
      </div>

      <h2 className="mt-8 text-xl font-semibold leading-relaxed">{q.content}</h2>

      <ul className="mt-6 space-y-3">
        {q.options.map((opt, idx) => {
          const isAnswer = idx === q.answerIdx;
          const isPicked = picked === idx;
          let cls = "border-border bg-card hover:border-primary";
          if (answered) {
            if (isAnswer) cls = "border-success bg-success/15";
            else if (isPicked) cls = "border-destructive bg-destructive/15";
            else cls = "border-border bg-card opacity-60";
          }
          return (
            <li key={idx}>
              <button
                onClick={() => onPick(idx)}
                disabled={answered}
                className={`flex w-full items-center gap-2 rounded-xl border p-4 text-left transition ${cls}`}
              >
                <span className="text-primary">{idx + 1}.</span>
                <span className="flex-1">{opt}</span>
                {answered && isAnswer && <Check className="h-4 w-4 text-success" />}
                {answered && isPicked && !isAnswer && <X className="h-4 w-4 text-destructive" />}
              </button>
            </li>
          );
        })}
      </ul>

      {error && <p className="mt-4 text-sm text-destructive">{error}</p>}
      {submitting && <p className="mt-4 text-sm text-muted-foreground">결과 집계 중…</p>}

      {showCombo && (
        <div
          className="pointer-events-none fixed inset-0 z-50 flex items-center justify-center"
          aria-hidden
        >
          <div
            className={`combo-pop select-none text-center ${
              combo >= 10 ? "combo-glow-strong" : combo >= 5 ? "combo-glow" : ""
            }`}
          >
            <div className="text-7xl">{combo >= 10 ? "🔥" : combo >= 5 ? "⚡" : "✨"}</div>
            <div className="mt-1 text-4xl font-extrabold text-primary">
              {combo} COMBO!
            </div>
          </div>
        </div>
      )}
    </main>
    </RequireAuth>
  );
}
