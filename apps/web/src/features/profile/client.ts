import { z } from "zod";
import { api } from "@/lib/api";

export const BadgeCatalogSchema = z.object({
  code: z.string(),
  name: z.string(),
  icon: z.string().nullable(),
  description: z.string().nullable(),
});
export type BadgeCatalog = z.infer<typeof BadgeCatalogSchema>;

export async function fetchAllBadges() {
  return api("/api/badges", { method: "GET", schema: z.array(BadgeCatalogSchema) });
}
