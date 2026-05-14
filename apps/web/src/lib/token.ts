import { z } from "zod";

const STORAGE_KEY = "yeokmieop.tokens";

export const TokensSchema = z.object({
  accessToken: z.string(),
  refreshToken: z.string(),
});
export type Tokens = z.infer<typeof TokensSchema>;

export function loadTokens(): Tokens | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? TokensSchema.parse(JSON.parse(raw)) : null;
  } catch {
    return null;
  }
}

export function saveTokens(tokens: Tokens): void {
  if (typeof window === "undefined") return;
  localStorage.setItem(STORAGE_KEY, JSON.stringify(tokens));
}

export function clearTokens(): void {
  if (typeof window === "undefined") return;
  localStorage.removeItem(STORAGE_KEY);
}

export function authHeader(): Record<string, string> {
  const t = loadTokens();
  return t ? { Authorization: `Bearer ${t.accessToken}` } : {};
}
