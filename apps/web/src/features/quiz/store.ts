import { create } from "zustand";
import type { Question } from "./client";

type AttemptDraft = { questionId: number; selectedIdx: number; timeSpentMs: number };

type QuizState = {
  sessionId: string | null;
  questions: Question[];
  cursor: number;
  answers: Record<number, number>;       // cursor → selectedIdx
  timeByCursor: Record<number, number>;  // cursor → ms
  cursorEnteredAt: number | null;
  combo: number;                         // 현재 연속 정답 수
  maxCombo: number;
  submitted: boolean;
  start: (sessionId: string, questions: Question[]) => void;
  /** 보기 선택 — 답·시간·콤보 확정 (cursor는 advance에서 진행). */
  select: (selectedIdx: number, correct: boolean) => void;
  advance: () => void;
  isLast: () => boolean;
  markSubmitted: () => void;
  buildAttempts: () => AttemptDraft[];
  reset: () => void;
};

export const useQuizStore = create<QuizState>((set, get) => ({
  sessionId: null,
  questions: [],
  cursor: 0,
  answers: {},
  timeByCursor: {},
  cursorEnteredAt: null,
  combo: 0,
  maxCombo: 0,
  submitted: false,

  start: (sessionId, questions) =>
    set({
      sessionId,
      questions,
      cursor: 0,
      answers: {},
      timeByCursor: {},
      cursorEnteredAt: Date.now(),
      combo: 0,
      maxCombo: 0,
      submitted: false,
    }),

  select: (selectedIdx, correct) => {
    const s = get();
    if (s.answers[s.cursor] !== undefined) return; // 중복 클릭 방지
    const now = Date.now();
    const elapsed = s.cursorEnteredAt ? now - s.cursorEnteredAt : 0;
    const combo = correct ? s.combo + 1 : 0;
    set({
      answers: { ...s.answers, [s.cursor]: selectedIdx },
      timeByCursor: { ...s.timeByCursor, [s.cursor]: Math.max(0, elapsed) },
      combo,
      maxCombo: Math.max(s.maxCombo, combo),
    });
  },

  advance: () => {
    const s = get();
    if (s.cursor >= s.questions.length - 1) return;
    set({ cursor: s.cursor + 1, cursorEnteredAt: Date.now() });
  },

  isLast: () => {
    const s = get();
    return s.cursor >= s.questions.length - 1;
  },

  markSubmitted: () => set({ submitted: true }),

  buildAttempts: () => {
    const { questions, answers, timeByCursor } = get();
    return questions.map((q, i) => ({
      questionId: q.id,
      selectedIdx: answers[i] ?? 0,
      timeSpentMs: Math.max(0, timeByCursor[i] ?? 0),
    }));
  },

  reset: () =>
    set({
      sessionId: null,
      questions: [],
      cursor: 0,
      answers: {},
      timeByCursor: {},
      cursorEnteredAt: null,
      combo: 0,
      maxCombo: 0,
      submitted: false,
    }),
}));
