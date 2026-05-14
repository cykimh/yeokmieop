"use client";

import { useEffect, useRef, useState } from "react";
import { X } from "lucide-react";
import { requestExplain } from "@/features/ai/client";
import { ApiError } from "@/lib/api";
import type { AttemptDetail } from "./client";

export function ExplanationModal({
  attempt,
  onClose,
}: {
  attempt: AttemptDetail | null;
  onClose: () => void;
}) {
  const dialogRef = useRef<HTMLDialogElement>(null);
  const [text, setText] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!attempt) return;
    const dlg = dialogRef.current;
    if (dlg && !dlg.open) dlg.showModal();
    setError(null);

    if (attempt.explanationCached && attempt.explanation) {
      setText(attempt.explanation);
      return;
    }
    setText(null);
    setLoading(true);
    requestExplain(attempt.questionId, attempt.selectedIdx)
      .then((r) => setText(r.explanation))
      .catch((e) => {
        if (e instanceof ApiError && e.status === 429) {
          setError("AI 호출 한도를 초과했습니다. 잠시 후 다시 시도해 주세요.");
        } else if (e instanceof ApiError) {
          setError(e.message);
        } else {
          setError("해설을 불러오지 못했습니다.");
        }
      })
      .finally(() => setLoading(false));
  }, [attempt]);

  if (!attempt) return null;

  return (
    <dialog
      ref={dialogRef}
      onClose={onClose}
      className="m-auto max-w-lg rounded-2xl bg-[--color-surface] text-[--color-text] backdrop:bg-black/60"
    >
      <div className="flex max-h-[80dvh] flex-col">
        <header className="flex items-start justify-between gap-4 border-b border-white/5 p-5">
          <p className="text-sm font-semibold">해설</p>
          <button
            type="button"
            onClick={() => dialogRef.current?.close()}
            aria-label="닫기"
            className="rounded-full p-1 text-[--color-muted] hover:text-white"
          >
            <X className="h-4 w-4" />
          </button>
        </header>

        <div className="space-y-4 overflow-y-auto p-5 text-sm leading-relaxed">
          <div>
            <p className="text-xs uppercase tracking-wider text-[--color-muted]">문제</p>
            <p className="mt-1">{attempt.content}</p>
          </div>

          <div>
            <p className="text-xs uppercase tracking-wider text-[--color-muted]">정답 / 내가 고른 답</p>
            <p className="mt-1">
              <span className="text-green-400">{attempt.answerIdx + 1}번</span>
              <span className="mx-2 text-[--color-muted]">vs</span>
              <span className={attempt.correct ? "text-green-400" : "text-red-400"}>
                {attempt.selectedIdx + 1}번
              </span>
            </p>
          </div>

          <div>
            <p className="text-xs uppercase tracking-wider text-[--color-muted]">해설</p>
            {loading && <p className="mt-1 text-[--color-muted]">생성 중…</p>}
            {error && <p className="mt-1 text-red-400">{error}</p>}
            {text && <p className="mt-1 whitespace-pre-wrap">{text}</p>}
          </div>
        </div>
      </div>
    </dialog>
  );
}
