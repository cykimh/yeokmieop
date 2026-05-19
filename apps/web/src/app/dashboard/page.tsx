"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Flame, Sword, Brain, Heart, Trophy, LogOut, Crown } from "lucide-react";
import { fetchMe, fetchStats, fetchStreak, fetchBadges, type Me, type Stats, type Streak, type Badge } from "@/features/dashboard/client";
import { StatRadar } from "@/features/dashboard/StatRadar";
import { CoachingCard } from "@/features/dashboard/CoachingCard";
import { GuestbookFeed } from "@/features/guestbook/GuestbookFeed";
import { rankProgress } from "@/features/rank/rank";
import { logout } from "@/lib/auth";
import { useRouter } from "next/navigation";
import { RequireAuth } from "@/features/auth/RequireAuth";
import { Card } from "@/components/ui/card";
import { Badge as BadgeChip } from "@/components/ui/badge";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

type Bundle = { me: Me; stats: Stats; streak: Streak; badges: Badge[] };

export default function DashboardPage() {
  const router = useRouter();
  const [data, setData] = useState<Bundle | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [me, stats, streak, badges] = await Promise.all([
          fetchMe(), fetchStats(), fetchStreak(), fetchBadges(),
        ]);
        if (active) setData({ me, stats, streak, badges });
      } catch (e) {
        if (active) setError(e instanceof Error ? e.message : "불러오기 실패");
      }
    })();
    return () => { active = false; };
  }, []);

  async function onLogout() {
    await logout();
    router.push("/login");
  }

  if (error) {
    return (
      <main className="mx-auto max-w-md p-8">
        <p className="text-destructive">{error}</p>
        <Link href="/login" className="text-primary">로그인 하러 가기 →</Link>
      </main>
    );
  }
  if (!data) {
    return <main className="mx-auto max-w-md p-8 text-muted-foreground">불러오는 중…</main>;
  }

  const { me, stats, streak, badges } = data;

  return (
    <RequireAuth>
    <main className="mx-auto max-w-3xl space-y-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <div>
          <p className="text-xs uppercase tracking-[0.3em] text-muted-foreground">Dashboard</p>
          <h1 className="mt-1 flex items-center gap-2 text-3xl font-bold">
            <Crown className="h-6 w-6 text-primary" /> {me.rankName}
            <span className="text-base font-normal text-muted-foreground">· {me.nickname}</span>
          </h1>
          <RankProgressLine level={me.level} exp={me.exp} nextRankAtLevel={me.nextRankAtLevel} />
        </div>
        <div className="flex items-center gap-2">
          <Link href="/ranking" className={cn(buttonVariants({ variant: "ghost" }), "rounded-full px-3 py-1.5 text-xs")}>
            랭킹
          </Link>
          <Link href="/profile" className={cn(buttonVariants({ variant: "ghost" }), "rounded-full px-3 py-1.5 text-xs")}>
            프로필
          </Link>
          <button onClick={onLogout} aria-label="logout" className={cn(buttonVariants({ variant: "ghost", size: "icon" }), "rounded-full")}>
            <LogOut className="h-5 w-5" />
          </button>
        </div>
      </header>

      <CoachingCard />

      <section className="grid gap-4 md:grid-cols-2">
        <Card>
          <h2 className="text-sm font-medium text-muted-foreground">능력치</h2>
          <div className="mt-3">
            <StatRadar stats={stats} />
            <div className="mt-4 grid grid-cols-3 gap-3 text-center text-sm">
              <Stat icon={<Sword className="h-4 w-4" />} label="STR" value={stats.str} colorClass="text-str" />
              <Stat icon={<Brain className="h-4 w-4" />} label="INT" value={stats.intelligence} colorClass="text-int" />
              <Stat icon={<Heart className="h-4 w-4" />} label="VIT" value={stats.vit} colorClass="text-vit" />
            </div>
          </div>
        </Card>

        <Card>
          <h2 className="text-sm font-medium text-muted-foreground">Streak</h2>
          <div className="mt-3">
            <div className="flex items-center gap-3">
              <Flame className="h-10 w-10 text-primary" />
              <div>
                <p className="text-4xl font-bold">{streak.current}일</p>
                <p className="text-xs text-muted-foreground">최장 {streak.longest}일</p>
              </div>
            </div>
            <p className="mt-4 text-xs text-muted-foreground">
              마지막 학습: {streak.lastActiveDate ?? "—"}
            </p>
          </div>
        </Card>
      </section>

      <Card>
        <h2 className="text-sm font-medium text-muted-foreground">{`뱃지 ${badges.length}개`}</h2>
        <div className="mt-3">
          {badges.length === 0 ? (
            <p className="text-sm text-muted-foreground">아직 획득한 뱃지가 없습니다. 첫 퀴즈를 시작해 보세요.</p>
          ) : (
            <ul className="flex flex-wrap gap-2">
              {badges.map((b) => (
                <li key={b.code}>
                  <BadgeChip variant="default">
                    <Trophy className="h-3 w-3" /> {b.name}
                  </BadgeChip>
                </li>
              ))}
            </ul>
          )}
        </div>
      </Card>

      <Card>
        <h2 className="text-sm font-medium text-muted-foreground">방명록</h2>
        <div className="mt-3">
          <GuestbookFeed />
        </div>
      </Card>

      <Link
        href="/quiz"
        className="group block w-full rounded-2xl bg-primary px-6 py-7 text-center text-primary-foreground shadow-lg shadow-primary/20 transition hover:scale-[1.02] hover:shadow-xl hover:shadow-primary/30"
      >
        <span className="block text-xs font-semibold uppercase tracking-[0.3em] opacity-70">
          Today&apos;s Quiz
        </span>
        <span className="mt-1 block text-2xl font-extrabold">
          오늘의 퀴즈 시작 <span className="inline-block transition group-hover:translate-x-1">→</span>
        </span>
      </Link>

      <p className="pt-2 text-center text-xs text-muted-foreground">
        &ldquo;역사를 잊은 민족에게 미래는 없다.&rdquo; — 단재 신채호
      </p>
    </main>
    </RequireAuth>
  );
}

function RankProgressLine({ level, exp, nextRankAtLevel }: { level: number; exp: number; nextRankAtLevel: number | null }) {
  const { progress, levelsToNext } = rankProgress(level);
  const pct = Math.round(progress * 100);
  return (
    <div className="mt-2 max-w-xs">
      <p className="text-xs text-muted-foreground">
        Lv.{level} · EXP {exp}
        {nextRankAtLevel === null ? " · 최고 관직" : ` · 다음 관직까지 ${levelsToNext}레벨`}
      </p>
      <div className="relative mt-1.5 h-5 w-full overflow-hidden rounded-full bg-border ring-1 ring-border">
        <div
          className="h-full rounded-full bg-primary/80 transition-all duration-500"
          style={{ width: `${nextRankAtLevel === null ? 100 : pct}%` }}
        />
        <span
          className="absolute inset-0 flex items-center justify-center text-[11px] font-bold tabular-nums text-white"
          style={{ textShadow: "0 1px 2px rgba(0,0,0,0.6)" }}
        >
          {nextRankAtLevel === null ? "MAX" : `${pct}%`}
        </span>
      </div>
    </div>
  );
}

const STAT_HELP: Record<string, string> = {
  STR: "사료 해독력 — 정답률 × 난이도로 산정",
  INT: "통찰력 — 풀이 속도(코호트 대비 백분위)",
  VIT: "정진력 — 연속 학습(streak) + 당일 풀이량",
};

function Stat({ icon, label, value, colorClass }: { icon: React.ReactNode; label: string; value: number; colorClass: string }) {
  return (
    <div
      className="cursor-help rounded-xl bg-accent p-3"
      title={STAT_HELP[label] ?? label}
    >
      <div className={cn("flex items-center justify-center gap-1", colorClass)}>
        {icon}
        <span className="text-xs uppercase">{label}</span>
      </div>
      <p className="mt-1 text-xl font-bold">{value}</p>
    </div>
  );
}
