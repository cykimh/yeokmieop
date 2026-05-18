import { z } from "zod";
import { api } from "@/lib/api";

export const ERAS = [
  "PREHISTORIC_GOJOSEON",
  "THREE_KINGDOMS",
  "NORTH_SOUTH",
  "GORYEO",
  "JOSEON_EARLY",
  "JOSEON_LATE",
  "ENLIGHTENMENT",
  "JAPANESE_OCCUPATION",
  "CONTEMPORARY",
] as const;
export type Era = (typeof ERAS)[number];

export const ERA_LABEL: Record<Era, string> = {
  PREHISTORIC_GOJOSEON: "선사·고조선",
  THREE_KINGDOMS: "삼국",
  NORTH_SOUTH: "남북국",
  GORYEO: "고려",
  JOSEON_EARLY: "조선 전기",
  JOSEON_LATE: "조선 후기",
  ENLIGHTENMENT: "개항기",
  JAPANESE_OCCUPATION: "일제강점기",
  CONTEMPORARY: "현대",
};

export const COUNTRY_LABEL: Record<string, string> = {
  KR: "한국",
  CN: "중국",
  JP: "일본",
  EU: "유럽",
  US: "미국",
};

export const CategorySchema = z.object({
  id: z.number(),
  code: z.string(),
  name: z.string(),
  era: z.string(),
  country: z.string(),
});
export type Category = z.infer<typeof CategorySchema>;

export const QuestionSchema = z.object({
  id: z.number(),
  categoryId: z.number(),
  content: z.string(),
  options: z.array(z.string()).length(4),
  difficulty: z.number(),
  answerIdx: z.number(),
});
export type Question = z.infer<typeof QuestionSchema>;

export const SessionStartSchema = z.object({
  sessionId: z.string(),
  categoryId: z.number(),
  questionCount: z.number(),
});

export const BadgeViewSchema = z.object({ code: z.string(), name: z.string() });

export const CompleteResponseSchema = z.object({
  session: z.object({
    correctCount: z.number(),
    expGained: z.number(),
    leveledUp: z.boolean(),
    newLevel: z.number(),
  }),
  statsDiff: z.object({
    str: z.number(),
    intelligence: z.number(),
    vit: z.number(),
  }),
  newBadges: z.array(BadgeViewSchema),
});
export type CompleteResponse = z.infer<typeof CompleteResponseSchema>;

export const AttemptDetailSchema = z.object({
  questionId: z.number(),
  content: z.string(),
  options: z.array(z.string()),
  answerIdx: z.number(),
  selectedIdx: z.number(),
  correct: z.boolean(),
  difficulty: z.number(),
  explanationCached: z.boolean(),
  explanation: z.string().nullable(),
  correctRatePercent: z.number().nullable(),
});
export type AttemptDetail = z.infer<typeof AttemptDetailSchema>;

export async function listCategories() {
  return api("/api/categories", { method: "GET", schema: z.array(CategorySchema) });
}

export async function sampleQuestions(categoryId: number, size = 10) {
  return api(`/api/questions?categoryId=${categoryId}&size=${size}`, {
    method: "GET",
    schema: z.array(QuestionSchema),
  });
}

/** 여러 카테고리 교차 추출. categoryIds 비우고 all=true면 전체 랜덤. */
export async function sampleAcross(
  categoryIds: number[],
  size = 10,
  all = false,
) {
  const qs = new URLSearchParams();
  if (all) {
    qs.set("all", "true");
  } else {
    categoryIds.forEach((id) => qs.append("categoryId", String(id)));
  }
  qs.set("size", String(size));
  return api(`/api/questions?${qs.toString()}`, {
    method: "GET",
    schema: z.array(QuestionSchema),
  });
}

export async function startSession(categoryId: number, questionCount: number) {
  return api("/api/quiz/sessions", {
    method: "POST",
    body: JSON.stringify({ categoryId, questionCount }),
    schema: SessionStartSchema,
  });
}

export async function completeSession(
  sessionId: string,
  attempts: { questionId: number; selectedIdx: number; timeSpentMs: number }[],
) {
  return api(`/api/quiz/sessions/${sessionId}/complete`, {
    method: "POST",
    body: JSON.stringify({ attempts }),
    schema: CompleteResponseSchema,
  });
}

export async function fetchSessionAttempts(sessionId: string) {
  return api(`/api/quiz/sessions/${sessionId}/attempts`, {
    method: "GET",
    schema: z.array(AttemptDetailSchema),
  });
}
