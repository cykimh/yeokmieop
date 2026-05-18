"use client";

import { useEffect, useState } from "react";
import { fetchRanking, recentSeasons, type RankingPage } from "@/features/ranking/client";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const SEASONS = recentSeasons(12);

export function RankingBoard() {
  const [season, setSeason] = useState(SEASONS[0]);
  const [page, setPage] = useState(0);
  const [data, setData] = useState<RankingPage | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetchRanking(season, page)
      .then((d) => active && setData(d))
      .catch((e) => active && setError(e instanceof Error ? e.message : "불러오기 실패"))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [season, page]);

  function onSeasonChange(s: string) {
    setSeason(s);
    setPage(0);
  }

  const totalPages = data ? Math.max(1, Math.ceil(data.total / data.pageSize)) : 1;

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between">
        <label className="text-sm text-muted-foreground">
          시즌&nbsp;
          <select
            value={season}
            onChange={(e) => onSeasonChange(e.target.value)}
            className="rounded-lg border border-border bg-card px-2 py-1 text-sm text-foreground"
          >
            {SEASONS.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </label>
        {data && (
          <p className="text-xs text-muted-foreground">참여자 {data.total}명</p>
        )}
      </div>

      {error && <p className="text-sm text-destructive">{error}</p>}
      {loading && <p className="text-sm text-muted-foreground">불러오는 중…</p>}

      {data && !loading && (
        <>
          {data.entries.length === 0 ? (
            <p className="rounded-2xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
              이 시즌에는 활동한 참여자가 없습니다.
            </p>
          ) : (
            <ul className="space-y-1.5">
              {data.entries.map((e) => (
                <li
                  key={`${e.rank}-${e.nickname}`}
                  className={cn(
                    "flex items-center gap-4 rounded-xl px-4 py-3",
                    e.isMe
                      ? "border border-primary bg-accent"
                      : "border border-border bg-card"
                  )}
                >
                  <span className="w-8 text-center text-lg font-bold text-primary">
                    {e.rank}
                  </span>
                  <span className="flex-1 font-medium">{e.nickname}</span>
                  <span className="text-sm text-muted-foreground">
                    Lv.{e.level} · EXP {e.exp}
                  </span>
                </li>
              ))}
            </ul>
          )}

          {data.me && (
            <div className="sticky bottom-4 mt-3 flex items-center gap-4 rounded-xl border border-primary bg-accent px-4 py-3 shadow-lg">
              <span className="w-8 text-center text-lg font-bold text-primary">
                {data.me.rank}
              </span>
              <span className="flex-1 font-medium">{data.me.nickname} (나)</span>
              <span className="text-sm text-muted-foreground">
                Lv.{data.me.level} · EXP {data.me.exp}
              </span>
            </div>
          )}

          <div className="flex items-center justify-center gap-4 pt-2">
            <Button
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              variant="outline"
              className="rounded-full px-4 py-1.5 text-sm"
            >
              이전
            </Button>
            <span className="text-xs text-muted-foreground">
              {page + 1} / {totalPages}
            </span>
            <Button
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              variant="outline"
              className="rounded-full px-4 py-1.5 text-sm"
            >
              다음
            </Button>
          </div>
        </>
      )}
    </div>
  );
}
