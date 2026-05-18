import { z } from "zod";
import { authHeader } from "./token";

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
