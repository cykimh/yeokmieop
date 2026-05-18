"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { signup } from "@/lib/auth";
import { ApiError } from "@/lib/api";
import { Field } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { Button, buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export default function SignupPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [nickname, setNickname] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await signup({ email, password, nickname });
      router.push("/dashboard");
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "회원가입 실패");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="mx-auto flex min-h-dvh max-w-sm flex-col justify-center px-6 py-16">
      <h1 className="text-3xl font-bold">캐릭터 만들기</h1>
      <p className="mt-2 text-sm text-muted-foreground">레벨 1, STR/INT/VIT 모두 10에서 시작합니다.</p>

      <form onSubmit={onSubmit} className="mt-8 space-y-4">
        <Field label="이메일" htmlFor="email">
          <Input
            id="email"
            type="email"
            value={email}
            autoComplete="email"
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </Field>
        <Field label="닉네임 (2~40자)" htmlFor="nickname">
          <Input
            id="nickname"
            type="text"
            value={nickname}
            autoComplete="username"
            onChange={(e) => setNickname(e.target.value)}
            required
          />
        </Field>
        <Field label="비밀번호 (8자 이상)" htmlFor="password">
          <Input
            id="password"
            type="password"
            value={password}
            autoComplete="new-password"
            onChange={(e) => setPassword(e.target.value)}
            required
          />
        </Field>
        {error && <p className="text-sm text-destructive">{error}</p>}
        <Button
          type="submit"
          disabled={loading}
          className="w-full rounded-full py-3"
        >
          {loading ? "생성 중…" : "캐릭터 생성"}
        </Button>
      </form>

      <p className="mt-6 text-center text-sm text-muted-foreground">
        이미 가입하셨나요?{" "}
        <Link href="/login" className={cn(buttonVariants({ variant: "link" }), "px-0")}>
          로그인
        </Link>
      </p>
    </main>
  );
}
