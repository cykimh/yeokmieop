"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { signup } from "@/lib/auth";
import { ApiError } from "@/lib/api";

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
      <p className="mt-2 text-sm text-[--color-muted]">레벨 1, STR/INT/VIT 모두 10에서 시작합니다.</p>

      <form onSubmit={onSubmit} className="mt-8 space-y-4">
        <Field label="이메일" value={email} onChange={setEmail} type="email" autoComplete="email" />
        <Field label="닉네임 (2~40자)" value={nickname} onChange={setNickname} autoComplete="username" />
        <Field label="비밀번호 (8자 이상)" value={password} onChange={setPassword} type="password" autoComplete="new-password" />
        {error && <p className="text-sm text-red-400">{error}</p>}
        <button
          type="submit"
          disabled={loading}
          className="w-full rounded-full bg-[--color-accent] py-3 font-semibold text-[--color-bg] transition hover:opacity-90 disabled:opacity-50"
        >
          {loading ? "생성 중…" : "캐릭터 생성"}
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-[--color-muted]">
        이미 가입하셨나요?{" "}
        <Link href="/login" className="text-[--color-accent] underline-offset-4 hover:underline">
          로그인
        </Link>
      </p>
    </main>
  );
}

function Field({
  label, value, onChange, type = "text", autoComplete,
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  type?: string;
  autoComplete?: string;
}) {
  return (
    <label className="block">
      <span className="text-sm text-[--color-muted]">{label}</span>
      <input
        type={type}
        value={value}
        autoComplete={autoComplete}
        onChange={(e) => onChange(e.target.value)}
        className="mt-1 w-full rounded-lg border border-white/10 bg-[--color-surface] px-4 py-3 outline-none focus:border-[--color-accent]"
        required
      />
    </label>
  );
}
