"use client";

import type { ActivityDay } from "@/features/dashboard/client";

/**
 * 최근 N일 GitHub contribution 스타일 격자.
 * 일별 풀이 수에 따라 색 진하기 4단계.
 */
export function StreakCalendar({
  activity,
  days = 30,
}: {
  activity: ActivityDay[];
  days?: number;
}) {
  const countMap = new Map(activity.map((a) => [a.date, a.count]));

  const today = new Date();
  today.setHours(0, 0, 0, 0);

  const cells: { date: string; count: number }[] = [];
  for (let i = days - 1; i >= 0; i--) {
    const d = new Date(today);
    d.setDate(today.getDate() - i);
    const iso = d.toISOString().slice(0, 10);
    cells.push({ date: iso, count: countMap.get(iso) ?? 0 });
  }

  return (
    <div className="grid gap-1" style={{ gridTemplateColumns: "repeat(15, minmax(0, 1fr))" }}>
      {cells.map((c) => (
        <div
          key={c.date}
          title={`${c.date} · ${c.count}문항`}
          className={"aspect-square rounded-[3px] " + intensity(c.count)}
        />
      ))}
    </div>
  );
}

function intensity(count: number): string {
  if (count === 0) return "bg-[--color-surface-2]";
  if (count < 5)   return "bg-[--color-accent]/30";
  if (count < 10)  return "bg-[--color-accent]/60";
  if (count < 20)  return "bg-[--color-accent]/85";
  return "bg-[--color-accent]";
}
