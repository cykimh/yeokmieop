"use client";

import { useEffect, useState } from "react";
import { Sparkles } from "lucide-react";
import { fetchCoaching } from "./client";

const FALLBACKS = [
  "오늘도 한 문제부터 시작해 보세요.",
  "어제의 자신보다 한 발자국 더.",
  "꾸준함이 가장 빠른 길입니다.",
  "지금 한 문제가 내일의 점수를 만듭니다.",
];

function fallback(): string {
  return FALLBACKS[Math.floor(Math.random() * FALLBACKS.length)];
}

export function CoachingCard() {
  const [message, setMessage] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    fetchCoaching()
      .then((r) => { if (active) setMessage(r.message); })
      .catch(() => { if (active) setMessage(fallback()); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, []);

  return (
    <section className="rounded-2xl border border-border bg-gradient-to-br from-card to-accent p-4">
      <div className="flex items-start gap-3">
        <Sparkles className="mt-0.5 h-5 w-5 shrink-0 text-primary" />
        <div className="flex-1 text-sm">
          <p className="text-xs uppercase tracking-wider text-muted-foreground">오늘의 코칭</p>
          <p className="mt-1 leading-relaxed">
            {loading ? <span className="text-muted-foreground">불러오는 중…</span> : message}
          </p>
        </div>
      </div>
    </section>
  );
}
