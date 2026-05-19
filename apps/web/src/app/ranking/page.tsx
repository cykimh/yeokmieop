import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { RankingBoard } from "@/features/ranking/RankingBoard";
import { RequireAuth } from "@/features/auth/RequireAuth";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export default function RankingPage() {
  return (
    <main className="mx-auto max-w-2xl space-y-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <Link
          href="/dashboard"
          className={cn(buttonVariants({ variant: "ghost" }), "inline-flex items-center gap-1 text-sm")}
        >
          <ArrowLeft className="h-4 w-4" /> 대시보드
        </Link>
        <h1 className="text-2xl font-bold">시즌 랭킹</h1>
      </header>
      <p className="text-sm text-muted-foreground">
        해당 월에 한 문제 이상 푼 참여자를 누적 관직(Lv·EXP) 순으로 보여줍니다.
      </p>
      <RequireAuth>
        <RankingBoard />
      </RequireAuth>
    </main>
  );
}
