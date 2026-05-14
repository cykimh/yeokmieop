import { z } from "zod";
import { api } from "./api";
import { saveTokens, clearTokens } from "./token";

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

export function logout() {
  clearTokens();
}
