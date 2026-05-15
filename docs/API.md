# API — 역미업(yeokmieop) v1

> 모든 응답은 `application/json`. 인증 필요 엔드포인트는 `Authorization: Bearer <accessToken>`.
> 상세 스펙은 `/swagger-ui.html` (springdoc-openapi 자동 생성)에서 확인.

## 공통

- Base URL: `https://api.yeokmieop.io` (로컬: `http://localhost:8080`)
- 에러 응답 포맷:
  ```json
  { "error": { "code": "INVALID_CREDENTIALS", "message": "이메일 또는 비밀번호가 올바르지 않습니다." } }
  ```
- 시간은 ISO-8601 (UTC), 클라이언트가 KST 변환

## 인증

| Method | Path | 설명 |
| --- | --- | --- |
| POST | `/api/auth/signup` | 이메일/비밀번호/닉네임 가입. 응답: 사용자 + 토큰 쌍 |
| POST | `/api/auth/login` | 로그인 |
| POST | `/api/auth/refresh` | refresh token으로 access token 재발급 |
| POST | `/api/auth/logout` | refresh token 무효화 |

### POST /api/auth/signup
**Request**
```json
{ "email": "u@example.com", "password": "********", "nickname": "역사고수" }
```
**Response 201**
```json
{
  "user": {
    "id": "...", "email": "...", "nickname": "...",
    "level": 1, "exp": 0,
    "rankCode": "COMMONER", "rankName": "백성", "nextRankAtLevel": 6
  },
  "tokens": { "accessToken": "...", "refreshToken": "..." }
}
```

`rankCode`는 enum 코드(COMMONER/HYANGNI/HYEONGAM/GUNSU/GWANCHALSA/PANSEO/YEONGUIJEONG), `rankName`은 한글 표기. 최고 등급(영의정) 도달 시 `nextRankAtLevel`은 null.

## 사용자/스탯

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/users/me` | 내 프로필 |
| GET | `/api/users/me/stats` | 스탯 (레이더 차트 데이터) |
| GET | `/api/users/me/streak` | streak 정보 + 최근 30일 캘린더 |
| GET | `/api/users/me/badges` | 획득 뱃지 목록 |
| GET | `/api/users/me/activity?days=30` | 최근 N일 일별 풀이 수 (KST). `[{date, count}, ...]` |

## 카테고리/문제

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/categories` | 시대 × 국가 카테고리 목록. 응답에 `era`, `country` 포함 |
| GET | `/api/questions?categoryId=&difficulty=&size=10` | 출제용 문항 N개 |

### GET /api/categories
**Response 200**
```json
[
  { "id": 3, "code": "KR_ANCIENT",       "name": "한국 고대", "era": "ANCIENT",       "country": "KR" },
  { "id": 4, "code": "KR_MEDIEVAL",      "name": "한국 중세", "era": "MEDIEVAL",      "country": "KR" },
  { "id": 5, "code": "KR_EARLY_MODERN",  "name": "한국 근세", "era": "EARLY_MODERN",  "country": "KR" },
  { "id": 6, "code": "KR_MODERN",        "name": "한국 근대", "era": "MODERN",        "country": "KR" },
  { "id": 7, "code": "KR_CONTEMPORARY",  "name": "한국 현대", "era": "CONTEMPORARY",  "country": "KR" }
]
```

`era` 값은 `ANCIENT`/`MEDIEVAL`/`EARLY_MODERN`/`MODERN`/`CONTEMPORARY`, `country` 값은 ISO 2자리(`KR` 등). `UNIQUE(era, country)` 제약 — 한 (시대, 국가) 셀당 한 행.

## 퀴즈 세션

| Method | Path | 설명 |
| --- | --- | --- |
| POST | `/api/quiz/sessions` | 세션 시작 (question_count, category_id) |
| POST | `/api/quiz/sessions/{id}/complete` | 풀이 결과 일괄 제출 |
| GET | `/api/quiz/sessions/{id}/attempts` | 세션의 풀이별 상세 (정/오답, 정답 인덱스, 캐싱된 해설 여부) — 결과 페이지용 |
| GET | `/api/quiz/sessions/{id}` | 세션 결과 리포트 |

### POST /api/quiz/sessions/{id}/complete
**Request**
```json
{
  "attempts": [
    { "questionId": 12, "selectedIdx": 2, "timeSpentMs": 7321 },
    { "questionId": 13, "selectedIdx": 0, "timeSpentMs": 4012 }
  ]
}
```
**Response 200**
```json
{
  "session": { "correctCount": 8, "expGained": 105, "leveledUp": true, "newLevel": 2 },
  "statsDiff": { "str": +3, "intelligence": +1, "vit": +2 },
  "newBadges": [{ "code": "PERFECT_10", "name": "만점의 맛" }]
}
```

## AI 해설

| Method | Path | 설명 |
| --- | --- | --- |
| POST | `/api/ai/explain` | `{ questionId, userAnswerIdx }`. 캐싱된 해설 있으면 즉시, 없으면 Claude 호출 후 저장 |

## 대시보드

| Method | Path | 설명 |
| --- | --- | --- |
| GET | `/api/dashboard` | 통합 응답: user + stats + streak + last7days 학습 |
| GET | `/api/dashboard/coaching` | 오늘의 코칭 한 줄 (Claude) |

## 상태 코드

- 200/201: 성공
- 400: 입력 검증 실패 (`code: VALIDATION_ERROR`)
- 401: 토큰 없음/만료 (`code: UNAUTHORIZED`)
- 403: 권한 없음
- 404: 리소스 없음
- 409: 닉네임/이메일 중복 (`code: DUPLICATE_NICKNAME`)
- 429: rate limit
- 500: 서버 오류
