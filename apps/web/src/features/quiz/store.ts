import { create } from "zustand";
import type { Question } from "./client";

type AttemptDraft = { questionId: number; selectedIdx: number; timeSpentMs: number };

type QuizState = {
  sessionId: string | null;
  questions: Question[];
  attempts: AttemptDraft[];
  startedAt: number | null;
  cursor: number;
  start: (sessionId: string, questions: Question[]) => void;
  answer: (selectedIdx: number) => void;
  reset: () => void;
};

export const useQuizStore = create<QuizState>((set, get) => ({
  sessionId: null,
  questions: [],
  attempts: [],
  startedAt: null,
  cursor: 0,
  start: (sessionId, questions) =>
    set({ sessionId, questions, attempts: [], cursor: 0, startedAt: Date.now() }),
  answer: (selectedIdx) => {
    const { questions, cursor, attempts, startedAt } = get();
    const now = Date.now();
    const previousElapsed = attempts.reduce((sum, a) => sum + a.timeSpentMs, 0);
    const elapsedTotal = startedAt ? now - startedAt : 0;
    const timeSpentMs = Math.max(0, elapsedTotal - previousElapsed);
    set({
      attempts: [
        ...attempts,
        { questionId: questions[cursor].id, selectedIdx, timeSpentMs },
      ],
      cursor: cursor + 1,
    });
  },
  reset: () => set({ sessionId: null, questions: [], attempts: [], cursor: 0, startedAt: null }),
}));
