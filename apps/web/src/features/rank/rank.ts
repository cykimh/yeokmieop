// Java enum io.yeokmieop.api.gamification.Rank 의 FE 미러.
// 백엔드 응답의 rankCode와 1:1 매핑.

export type RankCode =
  | "COMMONER"
  | "HYANGNI"
  | "HYEONGAM"
  | "GUNSU"
  | "GWANCHALSA"
  | "PANSEO"
  | "YEONGUIJEONG";

export type RankSpec = {
  code: RankCode;
  name: string;
  minLevel: number;
};

export const RANKS: RankSpec[] = [
  { code: "COMMONER",     name: "백성",   minLevel: 1  },
  { code: "HYANGNI",      name: "향리",   minLevel: 6  },
  { code: "HYEONGAM",     name: "현감",   minLevel: 11 },
  { code: "GUNSU",        name: "군수",   minLevel: 16 },
  { code: "GWANCHALSA",   name: "관찰사", minLevel: 21 },
  { code: "PANSEO",       name: "판서",   minLevel: 26 },
  { code: "YEONGUIJEONG", name: "영의정", minLevel: 31 },
];

export function rankForLevel(level: number): RankSpec {
  let current = RANKS[0];
  for (const r of RANKS) {
    if (level >= r.minLevel) current = r;
    else break;
  }
  return current;
}

export function nextRank(code: RankCode): RankSpec | null {
  const idx = RANKS.findIndex((r) => r.code === code);
  return idx < 0 || idx + 1 >= RANKS.length ? null : RANKS[idx + 1];
}

/** 현재 등급 안에서의 진행률 (0~1). 최고 등급이면 항상 1. */
export function rankProgress(level: number): { progress: number; levelsToNext: number | null } {
  const cur = rankForLevel(level);
  const next = nextRank(cur.code);
  if (!next) return { progress: 1, levelsToNext: null };
  const span = next.minLevel - cur.minLevel;
  const passed = level - cur.minLevel;
  return { progress: Math.max(0, Math.min(1, passed / span)), levelsToNext: next.minLevel - level };
}
