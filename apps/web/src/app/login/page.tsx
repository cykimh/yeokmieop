"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { login } from "@/lib/auth";
import { ApiError } from "@/lib/api";

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    setLoading(true);
    setError(null);
    try {
      await login({ email, password });
      router.push("/dashboard");
    } catch (err) {
      setError(err instanceof ApiError ? err.message : "로그인 실패");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="mx-auto flex min-h-dvh max-w-sm flex-col justify-center px-6 py-16">
      <h1 className="text-3xl font-bold">로그인</h1>
      <p className="mt-2 text-sm text-[--color-muted]">역미업에 다시 오신 걸 환영합니다.</p>

      <form onSubmit={onSubmit} className="mt-8 space-y-4">
        <Field label="이메일" value={email} onChange={setEmail} type="email" autoComplete="email" />
        <Field label="비밀번호" value={password} onChange={setPassword} type="password" autoComplete="current-password" />
        {error && <p className="text-sm text-red-400">{error}</p>}
        <button
          type="submit"
          disabled={loading}
          className="w-full rounded-full bg-[--color-accent] py-3 font-semibold text-[--color-bg] transition hover:opacity-90 disabled:opacity-50"
        >
          {loading ? "처리 중…" : "로그인"}
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-[--color-muted]">
        계정이 없으신가요?{" "}
        <Link href="/signup" className="text-[--color-accent] underline-offset-4 hover:underline">
          회원가입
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
