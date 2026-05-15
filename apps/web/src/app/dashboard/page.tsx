"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { Flame, Sword, Brain, Heart, Trophy, LogOut, Crown } from "lucide-react";
import { fetchMe, fetchStats, fetchStreak, fetchBadges, type Me, type Stats, type Streak, type Badge } from "@/features/dashboard/client";
import { StatRadar } from "@/features/dashboard/StatRadar";
import { CoachingCard } from "@/features/dashboard/CoachingCard";
import { rankProgress } from "@/features/rank/rank";
import { logout } from "@/lib/auth";
import { useRouter } from "next/navigation";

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

  function onLogout() {
    logout();
    router.push("/login");
  }

  if (error) {
    return (
      <main className="mx-auto max-w-md p-8">
        <p className="text-red-400">{error}</p>
        <Link href="/login" className="text-[--color-accent]">로그인 하러 가기 →</Link>
      </main>
    );
  }
  if (!data) {
    return <main className="mx-auto max-w-md p-8 text-[--color-muted]">불러오는 중…</main>;
  }

  const { me, stats, streak, badges } = data;

  return (
    <main className="mx-auto max-w-3xl space-y-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <div>
          <p className="text-xs uppercase tracking-[0.3em] text-[--color-muted]">Dashboard</p>
          <h1 className="mt-1 flex items-center gap-2 text-3xl font-bold">
            <Crown className="h-6 w-6 text-yellow-400" /> {me.rankName}
            <span className="text-base font-normal text-[--color-muted]">· {me.nickname}</span>
          </h1>
          <RankProgressLine level={me.level} exp={me.exp} nextRankAtLevel={me.nextRankAtLevel} />
        </div>
        <div className="flex items-center gap-2">
          <Link href="/profile" className="rounded-full px-3 py-1.5 text-xs text-[--color-muted] hover:text-white">
            프로필
          </Link>
          <button onClick={onLogout} aria-label="logout" className="rounded-full p-2 text-[--color-muted] hover:text-white">
            <LogOut className="h-5 w-5" />
          </button>
        </div>
      </header>

      <CoachingCard />

      <section className="grid gap-4 md:grid-cols-2">
        <Card title="능력치">
          <StatRadar stats={stats} />
          <div className="mt-4 grid grid-cols-3 gap-3 text-center text-sm">
            <Stat icon={<Sword className="h-4 w-4" />} label="STR" value={stats.str} color="var(--color-str)" />
            <Stat icon={<Brain className="h-4 w-4" />} label="INT" value={stats.intelligence} color="var(--color-int)" />
            <Stat icon={<Heart className="h-4 w-4" />} label="VIT" value={stats.vit} color="var(--color-vit)" />
          </div>
        </Card>

        <Card title="Streak">
          <div className="flex items-center gap-3">
            <Flame className="h-10 w-10 text-orange-400" />
            <div>
              <p className="text-4xl font-bold">{streak.current}일</p>
              <p className="text-xs text-[--color-muted]">최장 {streak.longest}일</p>
            </div>
          </div>
          <p className="mt-4 text-xs text-[--color-muted]">
            마지막 학습: {streak.lastActiveDate ?? "—"}
          </p>
        </Card>
      </section>

      <Card title={`뱃지 ${badges.length}개`}>
        {badges.length === 0 ? (
          <p className="text-sm text-[--color-muted]">아직 획득한 뱃지가 없습니다. 첫 퀴즈를 시작해 보세요.</p>
        ) : (
          <ul className="flex flex-wrap gap-2">
            {badges.map((b) => (
              <li key={b.code} className="flex items-center gap-1 rounded-full bg-[--color-surface-2] px-3 py-1 text-xs">
                <Trophy className="h-3 w-3 text-yellow-400" /> {b.name}
              </li>
            ))}
          </ul>
        )}
      </Card>

      <Link
        href="/quiz"
        className="block w-full rounded-full bg-[--color-accent] py-4 text-center font-semibold text-[--color-bg] transition hover:opacity-90"
      >
        오늘의 퀴즈 시작 →
      </Link>

      <p className="pt-2 text-center text-xs text-[--color-muted]">
        “역사를 잊은 민족에게 미래는 없다.” — 단재 신채호
      </p>
    </main>
  );
}

function Card({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="rounded-2xl border border-white/5 bg-[--color-surface] p-5">
      <h2 className="text-sm font-medium text-[--color-muted]">{title}</h2>
      <div className="mt-3">{children}</div>
    </section>
  );
}

function RankProgressLine({ level, exp, nextRankAtLevel }: { level: number; exp: number; nextRankAtLevel: number | null }) {
  const { progress, levelsToNext } = rankProgress(level);
  return (
    <div className="mt-2 max-w-xs">
      <p className="text-xs text-[--color-muted]">
        Lv.{level} · EXP {exp}
        {nextRankAtLevel === null ? " · 최고 관직" : ` · 다음 관직까지 ${levelsToNext}레벨`}
      </p>
      <div className="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-white/5">
        <div
          className="h-full bg-yellow-400 transition-all"
          style={{ width: `${Math.round(progress * 100)}%` }}
        />
      </div>
    </div>
  );
}

function Stat({ icon, label, value, color }: { icon: React.ReactNode; label: string; value: number; color: string }) {
  return (
    <div className="rounded-xl bg-[--color-surface-2] p-3">
      <div className="flex items-center justify-center gap-1" style={{ color }}>
        {icon}
        <span className="text-xs uppercase">{label}</span>
      </div>
      <p className="mt-1 text-xl font-bold">{value}</p>
    </div>
  );
}
