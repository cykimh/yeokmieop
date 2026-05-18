"use client";

import { useEffect, useState } from "react";
import { Check, X } from "lucide-react";
import { fetchSessionAttempts, type AttemptDetail } from "./client";
import { ExplanationModal } from "./ExplanationModal";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export function AttemptReview({ sessionId }: { sessionId: string }) {
  const [items, setItems] = useState<AttemptDetail[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<AttemptDetail | null>(null);

  useEffect(() => {
    let active = true;
    fetchSessionAttempts(sessionId)
      .then((d) => { if (active) setItems(d); })
      .catch((e) => { if (active) setError(e instanceof Error ? e.message : "불러오기 실패"); });
    return () => { active = false; };
  }, [sessionId]);

  if (error) return <p className="text-sm text-destructive">{error}</p>;
  if (!items) return <p className="text-sm text-muted-foreground">풀이 내역 불러오는 중…</p>;

  return (
    <>
      <ul className="space-y-2">
        {items.map((a, idx) => (
          <li
            key={a.questionId}
            className="flex items-start gap-3 rounded-xl border border-border bg-card p-3"
          >
            <span
              className={cn(
                "mt-1 inline-flex h-5 w-5 shrink-0 items-center justify-center rounded-full text-xs",
                a.correct
                  ? "bg-success/15 text-success"
                  : "bg-destructive/15 text-destructive"
              )}
            >
              {a.correct ? <Check className="h-3 w-3" /> : <X className="h-3 w-3" />}
            </span>
            <div className="flex-1 text-sm">
              <p className="text-xs text-muted-foreground">
                Q{idx + 1} · 난이도 {"★".repeat(a.difficulty)}
                {a.correctRatePercent !== null && (
                  <span> · 전체 정답률 {a.correctRatePercent}%</span>
                )}
              </p>
              <p className="mt-0.5 line-clamp-2">{a.content}</p>
            </div>
            <button
              type="button"
              onClick={() => setSelected(a)}
              className={cn(buttonVariants({ variant: "outline", size: "xs" }), "shrink-0 rounded-full")}
            >
              해설
            </button>
          </li>
        ))}
      </ul>
      <ExplanationModal attempt={selected} onClose={() => setSelected(null)} />
    </>
  );
}
