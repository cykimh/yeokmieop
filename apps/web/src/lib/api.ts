import { z } from "zod";
import { authHeader, loadTokens, saveTokens, clearTokens, TokensSchema } from "./token";

// Browser: default to "" so requests stay same-origin and go through the
// Next.js rewrite proxy in next.config.ts (/api/:path* -> API). This avoids
// cross-origin CORS entirely and is dev-port independent. An explicit
// NEXT_PUBLIC_API_BASE_URL always wins; server-side keeps an absolute fallback.
const BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL ??
  (typeof window === "undefined" ? "http://localhost:8081" : "");

export class ApiError extends Error {
  constructor(public code: string, message: string, public status: number) {
    super(message);
  }
}

const errorBody = z.object({
  error: z.object({ code: z.string(), message: z.string() }),
});

// Single-flight refresh: concurrent 401 responses share one refresh call.
let refreshPromise: Promise<boolean> | null = null;

async function attemptRefresh(): Promise<boolean> {
  if (refreshPromise) return refreshPromise;

  refreshPromise = (async () => {
    try {
      const tokens = loadTokens();
      if (!tokens) {
        clearTokens();
        return false;
      }
      const res = await fetch(`${BASE_URL}/api/auth/refresh`, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({ refreshToken: tokens.refreshToken }),
      });
      if (!res.ok) {
        clearTokens();
        return false;
      }
      const json = await res.json().catch(() => null);
      const parsed = TokensSchema.safeParse(json);
      if (!parsed.success) {
        clearTokens();
        return false;
      }
      saveTokens(parsed.data);
      return true;
    } catch {
      clearTokens();
      return false;
    } finally {
      refreshPromise = null;
    }
  })();

  return refreshPromise;
}

// Auth paths that should never trigger the 401 refresh loop.
function isAuthPath(path: string): boolean {
  return path.startsWith("/api/auth/");
}

export async function api<T>(
  path: string,
  init: RequestInit & { schema: z.ZodType<T> },
): Promise<T> {
  const res = await fetch(`${BASE_URL}${path}`, {
    ...init,
    headers: {
      "content-type": "application/json",
      ...authHeader(),
      ...(init.headers ?? {}),
    },
  });

  // 401 recovery: attempt single-flight refresh then retry once.
  if (res.status === 401 && !isAuthPath(path)) {
    const refreshed = await attemptRefresh();
    if (!refreshed) {
      // Refresh failed — clear state and redirect to login if in browser.
      clearTokens();
      if (typeof window !== "undefined") {
        const next = encodeURIComponent(window.location.pathname + window.location.search);
        window.location.assign(`/login?next=${next}`);
      }
      throw new ApiError("UNAUTHORIZED", "인증이 필요합니다.", 401);
    }

    // Retry original request with fresh tokens.
    const retry = await fetch(`${BASE_URL}${path}`, {
      ...init,
      headers: {
        "content-type": "application/json",
        ...authHeader(),
        ...(init.headers ?? {}),
      },
    });

    if (!retry.ok) {
      const body = await retry.json().catch(() => null);
      const parsed = errorBody.safeParse(body);
      if (parsed.success) {
        throw new ApiError(parsed.data.error.code, parsed.data.error.message, retry.status);
      }
      throw new ApiError("UNKNOWN", `HTTP ${retry.status}`, retry.status);
    }

    const json = await retry.json();
    return init.schema.parse(json);
  }

  if (!res.ok) {
    const body = await res.json().catch(() => null);
    const parsed = errorBody.safeParse(body);
    if (parsed.success) {
      throw new ApiError(parsed.data.error.code, parsed.data.error.message, res.status);
    }
    throw new ApiError("UNKNOWN", `HTTP ${res.status}`, res.status);
  }

  const json = await res.json();
  return init.schema.parse(json);
}
