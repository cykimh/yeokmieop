import { z } from "zod";
import { api } from "@/lib/api";

export const RankingEntrySchema = z.object({
  rank: z.number(),
  nickname: z.string(),
  level: z.number(),
  exp: z.number(),
  isMe: z.boolean(),
});
export type RankingEntry = z.infer<typeof RankingEntrySchema>;

export const RankingPageSchema = z.object({
  season: z.string(),
  page: z.number(),
  pageSize: z.number(),
  total: z.number(),
  entries: z.array(RankingEntrySchema),
  me: RankingEntrySchema.nullable(),
});
export type RankingPage = z.infer<typeof RankingPageSchema>;

export async function fetchRanking(season?: string, page = 0) {
  const qs = new URLSearchParams();
  if (season) qs.set("season", season);
  qs.set("page", String(page));
  return api(`/api/ranking?${qs.toString()}`, {
    method: "GET",
    schema: RankingPageSchema,
  });
}

/** 최근 N개월의 yyyy-MM 목록 (이번 달 → 과거 순). */
export function recentSeasons(count = 12): string[] {
  const out: string[] = [];
  const now = new Date();
  for (let i = 0; i < count; i++) {
    const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
    out.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`);
  }
  return out;
}
