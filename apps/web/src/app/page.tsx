import Link from "next/link";
import { Sword, Brain, Heart } from "lucide-react";

export default function HomePage() {
  return (
    <main className="mx-auto flex min-h-dvh max-w-3xl flex-col items-center justify-center gap-10 px-6 py-16">
      <header className="text-center">
        <p className="text-sm uppercase tracking-[0.3em] text-[--color-muted]">yeokmieop · v0.0.1</p>
        <h1 className="mt-3 text-5xl font-bold leading-tight">
          자격증을 <span className="text-[--color-accent]">RPG</span>처럼.
        </h1>
        <p className="mt-4 text-[--color-muted]">
          한국사 기출문제를 풀 때마다 스탯이 오르고, 레벨이 오르고, 뱃지가 쌓입니다.
        </p>
      </header>

      <section className="grid w-full grid-cols-3 gap-4">
        <StatCard icon={<Sword className="h-5 w-5" />} label="역사력" sub="STR" color="var(--color-str)" />
        <StatCard icon={<Brain className="h-5 w-5" />} label="집중력" sub="INT" color="var(--color-int)" />
        <StatCard icon={<Heart className="h-5 w-5" />} label="지속력" sub="VIT" color="var(--color-vit)" />
      </section>

      <div className="flex w-full max-w-xs flex-col gap-3">
        <Link
          href="/signup"
          className="rounded-full bg-[--color-accent] px-8 py-3 text-center font-semibold text-[--color-bg] transition hover:opacity-90"
        >
          시작하기 →
        </Link>
        <Link
          href="/login"
          className="rounded-full border border-white/10 px-8 py-3 text-center font-medium text-[--color-muted] transition hover:text-white"
        >
          이미 계정이 있어요
        </Link>
      </div>
    </main>
  );
}

function StatCard({ icon, label, sub, color }: { icon: React.ReactNode; label: string; sub: string; color: string }) {
  return (
    <div className="rounded-2xl border border-white/5 bg-[--color-surface] p-5">
      <div className="flex items-center gap-2" style={{ color }}>
        {icon}
        <span className="text-xs uppercase tracking-wider">{sub}</span>
      </div>
      <p className="mt-2 text-lg font-medium">{label}</p>
    </div>
  );
}
