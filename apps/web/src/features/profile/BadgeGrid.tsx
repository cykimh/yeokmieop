"use client";

import { Footprints, Flame, Star, GraduationCap, Moon, Trophy, Lock } from "lucide-react";
import type { BadgeCatalog } from "./client";

const ICON_MAP: Record<string, React.ComponentType<{ className?: string }>> = {
  FIRST_QUIZ: Footprints,
  STREAK_7: Flame,
  PERFECT_10: Star,
  STR_70: GraduationCap,
  NIGHT_OWL: Moon,
};

export function BadgeGrid({
  catalog,
  ownedCodes,
}: {
  catalog: BadgeCatalog[];
  ownedCodes: Set<string>;
}) {
  return (
    <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3">
      {catalog.map((b) => {
        const owned = ownedCodes.has(b.code);
        const Icon = ICON_MAP[b.code] ?? Trophy;
        return (
          <li
            key={b.code}
            className={
              "rounded-2xl border p-4 " +
              (owned
                ? "border-primary/40 bg-card"
                : "border-border bg-card/50 opacity-60")
            }
          >
            <div className="flex items-center gap-2">
              {owned ? (
                <Icon className="h-5 w-5 text-primary" />
              ) : (
                <Lock className="h-5 w-5 text-muted-foreground" />
              )}
              <p className="text-sm font-semibold">{b.name}</p>
            </div>
            {b.description && (
              <p className="mt-2 text-xs text-muted-foreground">{b.description}</p>
            )}
          </li>
        );
      })}
    </ul>
  );
}
