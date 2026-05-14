# 에이전트 시스템 프롬프트 버전 관리

실제 활성 프롬프트는 `.claude/agents/*.md`. 본 디렉토리는 변경 이력/실험 버전을 보관하는 용도.

## 파일 명명 규칙

`<agent>-vN.md` (예: `pm-v1.md`, `coding-v2.md`)

## 운영 원칙

1. `.claude/agents/`를 수정하면 동일 내용을 `docs/prompts/<agent>-vN.md`로 스냅샷
2. 큰 변경은 PR로, 변경 사유는 PR 본문에
3. A/B 비교 실험 시 두 버전 모두 보관 후 결과 기록
