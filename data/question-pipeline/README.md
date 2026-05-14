# question-pipeline

기출 문제(PDF/HWP/이미지/텍스트)를 → 구조화 JSON → Flyway SQL로 변환하는 파이프라인.

## 디렉토리

```
data/question-pipeline/
├── inputs/         # 원본 (PDF, txt 등) — git ignore 권장
├── parsed/         # 중간 JSON
├── parse.py        # 원본 → JSON (Claude API 활용)
├── to_sql.py       # JSON → V<N>__seed_*.sql
├── requirements.txt
└── README.md
```

## 사용 흐름

1. `inputs/` 디렉토리에 원본 파일 배치
2. `uv venv && uv pip install -r requirements.txt` (또는 `python -m venv .venv`)
3. `python parse.py inputs/2023_KH_INTRO.pdf --category KH_INTRO --out parsed/2023_KH_INTRO.json`
4. 결과를 사람이 검수
5. `python to_sql.py parsed/2023_KH_INTRO.json --version 3 --out ../../apps/api/src/main/resources/db/migration/V3__seed_2023_KH_INTRO.sql`
6. `pnpm infra:up && cd ../../apps/api && ./gradlew bootRun` — Flyway가 자동 적용

## 저작권 주의

기출 문제의 저작권/공공누리 적용 여부를 확인한 뒤 사용. 자체 제작 또는 LLM 합성 문제로 대체 가능.
