import { z } from "zod";
import { api } from "@/lib/api";

export const EntrySchema = z.object({
  id: z.number(),
  authorName: z.string(),
  body: z.string(),
  createdAt: z.string(),
});
export type Entry = z.infer<typeof EntrySchema>;

export const FeedSchema = z.object({
  entries: z.array(EntrySchema),
  page: z.number(),
  pageSize: z.number(),
  total: z.number(),
});
export type Feed = z.infer<typeof FeedSchema>;

export async function fetchGuestbook(page = 0, size = 20) {
  return api(`/api/guestbook?page=${page}&size=${size}`, {
    method: "GET",
    schema: FeedSchema,
  });
}

export async function postGuestbook(body: string) {
  return api("/api/guestbook", {
    method: "POST",
    body: JSON.stringify({ body }),
    schema: EntrySchema,
  });
}
