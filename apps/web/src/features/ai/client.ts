import { z } from "zod";
import { api } from "@/lib/api";

export const ExplainResponseSchema = z.object({
  explanation: z.string(),
  cached: z.boolean(),
});
export type ExplainResponse = z.infer<typeof ExplainResponseSchema>;

export async function requestExplain(questionId: number, selectedIdx: number) {
  return api("/api/ai/explain", {
    method: "POST",
    body: JSON.stringify({ questionId, selectedIdx }),
    schema: ExplainResponseSchema,
  });
}
