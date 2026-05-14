import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "역미업 — 자격증을 RPG처럼",
  description: "한국사 기출문제를 게이미피케이션으로. 스탯·레벨·뱃지로 학습 지속을.",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="ko">
      <body>{children}</body>
    </html>
  );
}
