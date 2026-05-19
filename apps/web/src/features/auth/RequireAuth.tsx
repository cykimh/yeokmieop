"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { loadTokens } from "@/lib/token";

interface RequireAuthProps {
  children: React.ReactNode;
}

/**
 * Client-side auth guard. Tokens live in localStorage so Next middleware
 * cannot read them; this component enforces authentication on the client.
 *
 * Renders null until the token check is complete to avoid flash of
 * unauthenticated content.
 */
export function RequireAuth({ children }: RequireAuthProps) {
  const router = useRouter();
  const [checked, setChecked] = useState(false);

  useEffect(() => {
    const tokens = loadTokens();
    if (!tokens) {
      router.replace("/login");
    } else {
      setChecked(true);
    }
  }, [router]);

  if (!checked) return null;

  return <>{children}</>;
}
