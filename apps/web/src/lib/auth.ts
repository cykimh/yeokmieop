import { z } from "zod";
import { api } from "./api";
import { saveTokens, clearTokens, loadTokens } from "./token";

export const UserSchema = z.object({
  id: z.string(),
  email: z.string(),
  nickname: z.string(),
  level: z.number(),
  exp: z.number(),
});
export type User = z.infer<typeof UserSchema>;

const TokenPairSchema = z.object({
  accessToken: z.string(),
  refreshToken: z.string(),
});

const AuthResponseSchema = z.object({
  user: UserSchema,
  tokens: TokenPairSchema,
});

const BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL ??
  (typeof window === "undefined" ? "http://localhost:8081" : "");

export async function signup(input: { email: string; password: string; nickname: string }) {
  const res = await api("/api/auth/signup", {
    method: "POST",
    body: JSON.stringify(input),
    schema: AuthResponseSchema,
  });
  saveTokens(res.tokens);
  return res.user;
}

export async function login(input: { email: string; password: string }) {
  const res = await api("/api/auth/login", {
    method: "POST",
    body: JSON.stringify(input),
    schema: AuthResponseSchema,
  });
  saveTokens(res.tokens);
  return res.user;
}

export async function logout(): Promise<void> {
  const tokens = loadTokens();
  if (tokens) {
    try {
      await fetch(`${BASE_URL}/api/auth/logout`, {
        method: "POST",
        headers: {
          "content-type": "application/json",
          Authorization: `Bearer ${tokens.accessToken}`,
        },
        body: JSON.stringify({ refreshToken: tokens.refreshToken }),
      });
    } catch {
      // Ignore server errors — logout is idempotent; clear local state regardless.
    }
  }
  clearTokens();
}
