import Link from "next/link";
import { Sword, Brain, Heart } from "lucide-react";
import { Card } from "@/components/ui/card";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export default function HomePage() {
  return (
    <main className="mx-auto flex min-h-dvh max-w-3xl flex-col items-center justify-center gap-10 px-6 py-16">
      <header className="text-center">
        <p className="text-sm uppercase tracking-[0.3em] text-muted-foreground">역미없 · yeokmieop</p>
        <h1 className="mt-3 text-balance text-4xl font-bold leading-[1.15] sm:text-5xl">
          역사를 잊은 민족에게<br />
          <span className="text-primary">미래</span>는 없다.
        </h1>
        <p className="mt-5 text-muted-foreground">
          단재 신채호의 격언에서 출발한 한국사 학습.<br />
          풀이마다 스탯·레벨·뱃지가 쌓입니다.
        </p>
      </header>

      <section className="grid w-full grid-cols-3 gap-4">
        <StatCard icon={<Sword className="h-5 w-5" />} label="역사력" sub="STR" colorClass="text-str" />
        <StatCard icon={<Brain className="h-5 w-5" />} label="집중력" sub="INT" colorClass="text-int" />
        <StatCard icon={<Heart className="h-5 w-5" />} label="지속력" sub="VIT" colorClass="text-vit" />
      </section>

      <div className="flex w-full max-w-xs flex-col gap-3">
        <Link
          href="/signup"
          className={cn(buttonVariants({ variant: "default" }), "rounded-full px-8 py-3 text-center")}
        >
          시작하기 →
        </Link>
        <Link
          href="/login"
          className={cn(buttonVariants({ variant: "outline" }), "rounded-full px-8 py-3 text-center")}
        >
          이미 계정이 있어요
        </Link>
      </div>
    </main>
  );
}

function StatCard({ icon, label, sub, colorClass }: { icon: React.ReactNode; label: string; sub: string; colorClass: string }) {
  return (
    <Card>
      <div className={cn("flex items-center gap-2", colorClass)}>
        {icon}
        <span className="text-xs uppercase tracking-wider">{sub}</span>
      </div>
      <p className="mt-2 text-lg font-medium">{label}</p>
    </Card>
  );
}
