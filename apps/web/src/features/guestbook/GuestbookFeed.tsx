"use client";

import { useEffect, useState } from "react";
import { fetchGuestbook, postGuestbook, type Entry } from "@/features/guestbook/client";
import { Textarea } from "@/components/ui/textarea";
import { Button } from "@/components/ui/button";

const MAX = 500;

export function GuestbookFeed() {
  const [entries, setEntries] = useState<Entry[] | null>(null);
  const [draft, setDraft] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [posting, setPosting] = useState(false);

  function load() {
    fetchGuestbook(0, 20)
      .then((f) => setEntries(f.entries))
      .catch((e) => setError(e instanceof Error ? e.message : "불러오기 실패"));
  }

  useEffect(load, []);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const body = draft.trim();
    if (!body) return;
    setPosting(true);
    setError(null);
    try {
      const created = await postGuestbook(body);
      setEntries((prev) => [created, ...(prev ?? [])]);
      setDraft("");
    } catch (err) {
      setError(err instanceof Error ? err.message : "작성 실패");
    } finally {
      setPosting(false);
    }
  }

  return (
    <div className="space-y-4">
      <form onSubmit={onSubmit} className="space-y-2">
        <Textarea
          value={draft}
          onChange={(e) => setDraft(e.target.value.slice(0, MAX))}
          rows={2}
          placeholder="다른 학습자에게 한마디 남겨보세요"
        />
        <div className="flex items-center justify-between">
          <span className="text-xs text-muted-foreground">{draft.length}/{MAX}</span>
          <Button
            type="submit"
            disabled={posting || draft.trim().length === 0}
            className="rounded-full px-5 py-1.5 text-sm"
          >
            {posting ? "남기는 중…" : "남기기"}
          </Button>
        </div>
      </form>

      {error && <p className="text-sm text-destructive">{error}</p>}

      {entries === null ? (
        <p className="text-sm text-muted-foreground">불러오는 중…</p>
      ) : entries.length === 0 ? (
        <p className="text-sm text-muted-foreground">아직 글이 없어요. 첫 글을 남겨보세요.</p>
      ) : (
        <ul className="space-y-2">
          {entries.map((e) => (
            <li key={e.id} className="rounded-xl bg-accent p-3">
              <div className="flex items-baseline justify-between">
                <span className="text-sm font-semibold">{e.authorName}</span>
                <span className="text-xs text-muted-foreground">
                  {new Date(e.createdAt).toLocaleDateString("ko-KR")}
                </span>
              </div>
              <p className="mt-1 whitespace-pre-wrap break-words text-sm">{e.body}</p>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
