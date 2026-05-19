"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ArrowLeft, Crown } from "lucide-react";
import {
  fetchMe, fetchStreak, fetchBadges, fetchActivity,
  type Me, type Streak, type Badge, type ActivityDay,
} from "@/features/dashboard/client";
import { fetchAllBadges, type BadgeCatalog } from "@/features/profile/client";
import { RequireAuth } from "@/features/auth/RequireAuth";
import { StreakCalendar } from "@/features/profile/StreakCalendar";
import { BadgeGrid } from "@/features/profile/BadgeGrid";
import { Card } from "@/components/ui/card";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

type Bundle = {
  me: Me;
  streak: Streak;
  owned: Badge[];
  catalog: BadgeCatalog[];
  activity: ActivityDay[];
};

export default function ProfilePage() {
  const [data, setData] = useState<Bundle | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [me, streak, owned, catalog, activity] = await Promise.all([
          fetchMe(), fetchStreak(), fetchBadges(), fetchAllBadges(), fetchActivity(30),
        ]);
        if (active) setData({ me, streak, owned, catalog, activity });
      } catch (e) {
        if (active) setError(e instanceof Error ? e.message : "불러오기 실패");
      }
    })();
    return () => { active = false; };
  }, []);

  if (error) return <main className="mx-auto max-w-md p-8 text-destructive">{error}</main>;
  if (!data) return <main className="mx-auto max-w-md p-8 text-muted-foreground">불러오는 중…</main>;

  const ownedCodes = new Set(data.owned.map((b) => b.code));

  return (
    <RequireAuth>
    <main className="mx-auto max-w-3xl space-y-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <Link href="/dashboard" className={cn(buttonVariants({ variant: "ghost" }), "inline-flex items-center gap-1 text-sm")}>
          <ArrowLeft className="h-4 w-4" /> 대시보드
        </Link>
        <h1 className="text-2xl font-bold">{data.me.nickname}</h1>
      </header>

      <Card>
        <h2 className="text-sm uppercase tracking-wider text-muted-foreground">관직</h2>
        <div className="mt-3 flex items-center gap-3">
          <Crown className="h-10 w-10 text-primary" />
          <div>
            <p className="text-3xl font-bold">{data.me.rankName}</p>
            <p className="text-xs text-muted-foreground">
              Lv.{data.me.level} · EXP {data.me.exp}
              {data.me.nextRankAtLevel === null
                ? " · 최고 관직"
                : ` · 다음 관직까지 ${data.me.nextRankAtLevel - data.me.level}레벨`}
            </p>
          </div>
        </div>
      </Card>

      <Card>
        <div className="flex items-baseline justify-between">
          <h2 className="text-sm uppercase tracking-wider text-muted-foreground">최근 30일</h2>
          <p className="text-xs text-muted-foreground">현재 {data.streak.current}일 · 최장 {data.streak.longest}일</p>
        </div>
        <div className="mt-4">
          <StreakCalendar activity={data.activity} days={30} />
        </div>
      </Card>

      <Card>
        <div className="flex items-baseline justify-between">
          <h2 className="text-sm uppercase tracking-wider text-muted-foreground">뱃지</h2>
          <p className="text-xs text-muted-foreground">{ownedCodes.size} / {data.catalog.length}</p>
        </div>
        <div className="mt-4">
          <BadgeGrid catalog={data.catalog} ownedCodes={ownedCodes} />
        </div>
      </Card>
    </main>
    </RequireAuth>
  );
}
