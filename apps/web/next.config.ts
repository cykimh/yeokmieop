import path from "node:path";
import type { NextConfig } from "next";

const config: NextConfig = {
  reactStrictMode: true,
  output: "standalone",
  outputFileTracingRoot: path.join(__dirname, "../../"),
  async rewrites() {
    return [
      {
        source: "/api/:path*",
        // 기본 8081 — 다른 사이드 프로젝트가 8080을 점유하므로 분리.
        destination: `${process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8081"}/api/:path*`,
      },
    ];
  },
};

export default config;
