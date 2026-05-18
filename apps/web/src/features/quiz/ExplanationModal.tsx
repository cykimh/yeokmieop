"use client";

import { useEffect, useState } from "react";
import { requestExplain } from "@/features/ai/client";
import { ApiError } from "@/lib/api";
import type { AttemptDetail } from "./client";
import {
  Dialog,
  DialogContent,
  DialogTitle,
  DialogDescription,
} from "@/components/ui/dialog";

export function ExplanationModal({
  attempt,
  onClose,
}: {
  attempt: AttemptDetail | null;
  onClose: () => void;
}) {
  const [text, setText] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!attempt) return;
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

  return (
    <Dialog open={attempt !== null} onOpenChange={(open) => { if (!open) onClose(); }}>
      <DialogContent className="max-h-[80dvh] overflow-y-auto">
        <DialogTitle>해설</DialogTitle>

        {attempt && (
          <div className="space-y-4 text-sm leading-relaxed">
            <div>
              <p className="text-xs uppercase tracking-wider text-muted-foreground">문제</p>
              <p className="mt-1">{attempt.content}</p>
            </div>

            <div>
              <DialogDescription className="text-xs uppercase tracking-wider">
                정답 / 내가 고른 답
              </DialogDescription>
              <p className="mt-1">
                <span className="text-success">{attempt.answerIdx + 1}번</span>
                <span className="mx-2 text-muted-foreground">vs</span>
                <span className={attempt.correct ? "text-success" : "text-destructive"}>
                  {attempt.selectedIdx + 1}번
                </span>
              </p>
            </div>

            {attempt.correctRatePercent !== null && (
              <div>
                <p className="text-xs uppercase tracking-wider text-muted-foreground">전체 정답률</p>
                <p className="mt-1">{attempt.correctRatePercent}%</p>
              </div>
            )}

            <div>
              <p className="text-xs uppercase tracking-wider text-muted-foreground">해설</p>
              {loading && <p className="mt-1 text-muted-foreground">생성 중…</p>}
              {error && <p className="mt-1 text-destructive">{error}</p>}
              {text && <p className="mt-1 whitespace-pre-wrap">{text}</p>}
            </div>
          </div>
        )}
      </DialogContent>
    </Dialog>
  );
}
