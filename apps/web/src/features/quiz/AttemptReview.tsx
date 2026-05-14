"use client";

import { useEffect, useState } from "react";
import { Check, X } from "lucide-react";
import { fetchSessionAttempts, type AttemptDetail } from "./client";
import { ExplanationModal } from "./ExplanationModal";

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

  if (error) return <p className="text-sm text-red-400">{error}</p>;
  if (!items) return <p className="text-sm text-[--color-muted]">풀이 내역 불러오는 중…</p>;

  return (
    <>
      <ul className="space-y-2">
        {items.map((a, idx) => (
          <li
            key={a.questionId}
            className="flex items-start gap-3 rounded-xl border border-white/5 bg-[--color-surface] p-3"
          >
            <span className="mt-1 inline-flex h-5 w-5 shrink-0 items-center justify-center rounded-full text-xs"
                  style={{
                    background: a.correct ? "rgba(34,197,94,0.15)" : "rgba(239,68,68,0.15)",
                    color: a.correct ? "rgb(74,222,128)" : "rgb(248,113,113)",
                  }}>
              {a.correct ? <Check className="h-3 w-3" /> : <X className="h-3 w-3" />}
            </span>
            <div className="flex-1 text-sm">
              <p className="text-[--color-muted] text-xs">Q{idx + 1} · 난이도 {"★".repeat(a.difficulty)}</p>
              <p className="mt-0.5 line-clamp-2">{a.content}</p>
            </div>
            <button
              type="button"
              onClick={() => setSelected(a)}
              className="shrink-0 rounded-full border border-white/10 px-3 py-1 text-xs text-[--color-muted] hover:border-[--color-accent] hover:text-white"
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
