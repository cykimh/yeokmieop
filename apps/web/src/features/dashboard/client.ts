import { z } from "zod";
import { api } from "@/lib/api";

export const MeSchema = z.object({
  id: z.string(),
  email: z.string(),
  nickname: z.string(),
  level: z.number(),
  exp: z.number(),
  rankCode: z.string(),
  rankName: z.string(),
  nextRankAtLevel: z.number().nullable(),
});

export const StatsSchema = z.object({
  str: z.number(),
  intelligence: z.number(),
  vit: z.number(),
});

export const StreakSchema = z.object({
  current: z.number(),
  longest: z.number(),
  lastActiveDate: z.string().nullable(),
});

export const BadgeSchema = z.object({
  code: z.string(),
  name: z.string(),
  icon: z.string().nullable(),
});

export type Me = z.infer<typeof MeSchema>;
export type Stats = z.infer<typeof StatsSchema>;
export type Streak = z.infer<typeof StreakSchema>;
export type Badge = z.infer<typeof BadgeSchema>;

export const ActivityDaySchema = z.object({
  date: z.string(),     // YYYY-MM-DD (KST 기준)
  count: z.number(),
});
export type ActivityDay = z.infer<typeof ActivityDaySchema>;

export async function fetchMe()      { return api("/api/users/me",        { method: "GET", schema: MeSchema }); }
export async function fetchStats()   { return api("/api/users/me/stats",  { method: "GET", schema: StatsSchema }); }
export async function fetchStreak()  { return api("/api/users/me/streak", { method: "GET", schema: StreakSchema }); }
export async function fetchBadges()  { return api("/api/users/me/badges", { method: "GET", schema: z.array(BadgeSchema) }); }
export async function fetchActivity(days = 30) {
  return api(`/api/users/me/activity?days=${days}`, {
    method: "GET",
    schema: z.array(ActivityDaySchema),
  });
}

export const CoachingSchema = z.object({ message: z.string() });
export async function fetchCoaching() {
  return api("/api/dashboard/coaching", { method: "GET", schema: CoachingSchema });
}
